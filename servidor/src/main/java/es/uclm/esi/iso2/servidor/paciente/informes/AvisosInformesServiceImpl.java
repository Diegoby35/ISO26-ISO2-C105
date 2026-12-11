package es.uclm.esi.iso2.servidor.paciente.informes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.notificacion.AvisoInforme;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.IAvisoInformeRepository;
import es.uclm.esi.iso2.servidor.notificacion.IEnvioAvisosInforme;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IControlAccesoPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;

/**
 * Implementación del CU06 - Notificación de disponibilidad de informes (D-49).
 *
 * <p>No cambia el CU18: lee los informes que firma el médico y, en cada pasada del temporizador, avisa de la versión
 * vigente de cada prueba (la última firmada, D-23) si todavía no tiene aviso. Como el identificador del aviso es
 * {@code AVISO-idInforme}, cada versión se avisa una sola vez y una corrección firmada después genera un aviso nuevo
 * de "informe actualizado". Procesar y marcar como leído se hacen bajo el bloqueo del repositorio de avisos.</p>
 */
public class AvisosInformesServiceImpl implements IAvisosInformesService {

    /** Nombre que se muestra si no se puede saber el tipo de la prueba (solicitud que no existe o fuera del catálogo). */
    static final String PRUEBA_SIN_TIPO = "Prueba diagnóstica";
    static final String SOLO_PACIENTES = "Solo un paciente identificado puede consultar sus avisos de informes.";
    static final String AVISO_NO_ENCONTRADO = "El aviso no existe o no es suyo.";
    static final String AVISO_OBLIGATORIO = "Indique el aviso que quiere marcar como leído.";
    static final String CANAL_OBLIGATORIO = "El canal de los avisos es obligatorio";

    private static final Comparator<Informe> POR_FECHA_DE_FIRMA = Comparator
            .comparing(Informe::fechaFirma, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Informe::idInforme);
    private static final BinaryOperator<Informe> MAYOR_VERSION =
            (a, b) -> a.version() >= b.version() ? a : b;

    private final IControlAccesoPaciente controlAcceso;
    private final IInformeRepository informes;
    private final ISolicitudRepository solicitudes;
    private final ICatalogoPruebas catalogo;
    private final IPacienteRepository pacientes;
    private final IAvisoInformeRepository avisos;
    private final IEnvioAvisosInforme envio;
    private final Clock reloj;

    public AvisosInformesServiceImpl(IControlAccesoPaciente controlAcceso, IInformeRepository informes,
                                     ISolicitudRepository solicitudes, ICatalogoPruebas catalogo,
                                     IPacienteRepository pacientes, IAvisoInformeRepository avisos,
                                     IEnvioAvisosInforme envio, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.informes = Objects.requireNonNull(informes, "El repositorio de informes es obligatorio");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.catalogo = Objects.requireNonNull(catalogo, "El catálogo de pruebas es obligatorio");
        this.pacientes = Objects.requireNonNull(pacientes, "El repositorio de pacientes es obligatorio");
        this.avisos = Objects.requireNonNull(avisos, "El repositorio de avisos es obligatorio");
        this.envio = Objects.requireNonNull(envio, "El envío de avisos es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoProcesamientoAvisos procesarInformesDisponibles(CanalNotificacion canal) {
        if (canal == null) {
            throw new IllegalArgumentException(CANAL_OBLIGATORIO);
        }
        synchronized (avisos) {
            List<ResultadoAvisoInforme> enviados = new ArrayList<>();
            int noAvisados = 0;
            for (Informe vigente : versionesVigentes()) {
                if (avisos.buscarPorId(AvisoInforme.identificador(vigente.idInforme())).isPresent()) {
                    continue;
                }
                Optional<AvisoInforme> aviso = avisar(vigente, canal);
                if (aviso.isPresent()) {
                    enviados.add(resultado(aviso.get()));
                } else {
                    noAvisados++;
                }
            }
            return new ResultadoProcesamientoAvisos(enviados, noAvisados);
        }
    }

    @Override
    public List<ResultadoAvisoInforme> consultarAvisos(String idPaciente) {
        autorizar(idPaciente);
        return avisos.buscarPorPaciente(idPaciente).stream().map(this::resultado).toList();
    }

    @Override
    public ResultadoAvisoInforme marcarComoLeido(String idPaciente, String idAviso) {
        autorizar(idPaciente);
        if (idAviso == null || idAviso.isBlank()) {
            throw new IllegalArgumentException(AVISO_OBLIGATORIO);
        }
        synchronized (avisos) {
            // Un aviso que no existe y uno de otro paciente dan el mismo error, sin identificadores (como el CU07)
            AvisoInforme aviso = avisos.buscarPorId(idAviso.strip())
                    .filter(a -> a.idPaciente().equals(idPaciente))
                    .orElseThrow(() -> new SecurityException(AVISO_NO_ENCONTRADO));
            if (aviso.estado() == EstadoNotificacion.LEIDA) {
                return resultado(aviso);
            }
            AvisoInforme leido = aviso.marcarLeido();
            avisos.guardar(leido);
            return resultado(leido);
        }
    }

    /** Última versión firmada de cada prueba, de la firmada antes a la firmada después. Los borradores no cuentan. */
    private List<Informe> versionesVigentes() {
        Map<String, Informe> porCita = informes.buscarTodos().stream()
                .filter(Informe::firmado)
                .collect(Collectors.toMap(Informe::idCita, i -> i, MAYOR_VERSION));
        return porCita.values().stream().sorted(POR_FECHA_DE_FIRMA).toList();
    }

    /**
     * Envía y guarda el aviso de un informe. Si el paciente no tiene ficha, no tiene dato de contacto para el canal o
     * el envío se rechaza, no se guarda nada y se vuelve a intentar en la siguiente pasada.
     */
    private Optional<AvisoInforme> avisar(Informe informe, CanalNotificacion canal) {
        Optional<FichaPaciente> ficha = pacientes.buscarPorId(informe.idPaciente());
        if (ficha.isEmpty() || !tieneContacto(ficha.get(), canal)) {
            return Optional.empty();
        }
        AvisoInforme aviso = AvisoInforme.enviado(informe.idInforme(), informe.idCita(), informe.idSolicitud(),
                informe.idPaciente(), informe.version(), canal, LocalDateTime.now(reloj));
        try {
            envio.enviar(aviso, ficha.get());
        } catch (IllegalStateException e) {
            return Optional.empty();
        }
        avisos.guardarSiNuevo(aviso);
        return Optional.of(aviso);
    }

    private static boolean tieneContacto(FichaPaciente ficha, CanalNotificacion canal) {
        return switch (canal) {
            case APP_MOVIL -> true;
            case CORREO_ELECTRONICO -> !ficha.correo().isBlank();
            case SMS -> !ficha.telefono().isBlank();
        };
    }

    private ResultadoAvisoInforme resultado(AvisoInforme aviso) {
        String nombrePrueba = solicitudes.buscarPorId(aviso.idSolicitud())
                .flatMap(solicitud -> catalogo.buscarPorCodigo(solicitud.codigoTipoPrueba()))
                .map(TipoPrueba::nombre)
                .orElse(PRUEBA_SIN_TIPO);
        return new ResultadoAvisoInforme(aviso.idAviso(), aviso.idInforme(), aviso.idCita(), aviso.idPaciente(),
                nombrePrueba, aviso.versionInforme(), aviso.esActualizacion(), aviso.canal(), aviso.fechaEnvio(),
                aviso.estado() == EstadoNotificacion.LEIDA);
    }

    private void autorizar(String idPaciente) {
        if (!controlAcceso.esPaciente(idPaciente)) {
            throw new SecurityException(SOLO_PACIENTES);
        }
    }
}

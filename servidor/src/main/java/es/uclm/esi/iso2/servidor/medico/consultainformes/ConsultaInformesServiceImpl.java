package es.uclm.esi.iso2.servidor.medico.consultainformes;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.integracion.pacs.EstudioImagen;
import es.uclm.esi.iso2.servidor.integracion.pacs.IRisPacs;
import es.uclm.esi.iso2.servidor.integracion.pacs.PacsNoDisponibleException;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/**
 * Implementación del CU19 sobre los repositorios compartidos con el CU18 y el CU20 y sobre el RIS/PACS (D-42).
 *
 * <p>Orden de las comprobaciones: médico autorizado, prueba o paciente a su cargo, datos del filtro y, por último,
 * que la prueba tenga un informe firmado. Solo lee: el CU19 no modifica nada.</p>
 */
public class ConsultaInformesServiceImpl implements IConsultaInformesService {

    static final String SIN_PERMISO = "Solo un médico autorizado puede consultar informes de pruebas";
    static final String PRUEBA_AJENA = "La prueba indicada no existe o no es de un paciente a su cargo";
    static final String PACIENTE_AJENO = "El paciente indicado no existe o no está a su cargo";
    static final String SIN_INFORME_FIRMADO = "La prueba todavía no tiene un informe firmado";
    static final String ESTUDIO_DE_OTRO_PACIENTE = "El estudio del PACS no corresponde al paciente del informe";
    static final String ESTUDIO_DE_OTRA_PRUEBA = "El estudio del PACS no corresponde a la prueba del informe";

    private static final Comparator<ResumenInforme> MAS_RECIENTE_PRIMERO = Comparator
            .comparing(ResumenInforme::fechaRealizacion, Comparator.reverseOrder())
            .thenComparing(ResumenInforme::idCita);

    private final IControlAccesoMedico controlAcceso;
    private final IPacienteRepository pacientes;
    private final ICitaRepository citas;
    private final ISolicitudRepository solicitudes;
    private final IRealizacionRepository realizaciones;
    private final IInformeRepository informes;
    private final ICatalogoPruebas catalogo;
    private final IRisPacs risPacs;

    public ConsultaInformesServiceImpl(IControlAccesoMedico controlAcceso, IPacienteRepository pacientes,
                                       ICitaRepository citas, ISolicitudRepository solicitudes,
                                       IRealizacionRepository realizaciones, IInformeRepository informes,
                                       ICatalogoPruebas catalogo, IRisPacs risPacs) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.pacientes = Objects.requireNonNull(pacientes);
        this.citas = Objects.requireNonNull(citas);
        this.solicitudes = Objects.requireNonNull(solicitudes);
        this.realizaciones = Objects.requireNonNull(realizaciones);
        this.informes = Objects.requireNonNull(informes);
        this.catalogo = Objects.requireNonNull(catalogo);
        this.risPacs = Objects.requireNonNull(risPacs);
    }

    @Override
    public List<ResumenInforme> buscarInformes(String idMedico, FiltroInformes filtro) {
        String medico = comprobarMedico(idMedico);
        FiltroInformes criterio = filtro == null ? FiltroInformes.ninguno() : filtro;
        if (criterio.idPaciente() != null && !pacientes.esPacienteDelMedico(criterio.idPaciente(), medico)) {
            throw new SecurityException(PACIENTE_AJENO);
        }
        if (criterio.codigoTipoPrueba() != null && catalogo.buscarPorCodigo(criterio.codigoTipoPrueba()).isEmpty()) {
            throw new IllegalArgumentException(
                    "El tipo de prueba «" + criterio.codigoTipoPrueba() + "» no está en el catálogo");
        }
        return vigentesPorCita().values().stream()
                .filter(informe -> pacientes.esPacienteDelMedico(informe.idPaciente(), medico))
                .filter(informe -> criterio.idPaciente() == null || criterio.idPaciente().equals(informe.idPaciente()))
                .map(this::resumen)
                .flatMap(Optional::stream)
                .filter(resumen -> criterio.codigoTipoPrueba() == null
                        || criterio.codigoTipoPrueba().equals(resumen.codigoTipoPrueba()))
                .filter(resumen -> criterio.incluyeFecha(resumen.fechaRealizacion().toLocalDate()))
                .sorted(MAS_RECIENTE_PRIMERO)
                .toList();
    }

    @Override
    public InformeConsultado consultarInforme(String idMedico, String idCita) {
        String medico = comprobarMedico(idMedico);
        Cita cita = pruebaDelMedico(medico, idCita);
        List<Informe> firmadas = informes.buscarPorCita(cita.getId()).stream().filter(Informe::firmado).toList();
        if (firmadas.isEmpty()) {
            throw new IllegalStateException(SIN_INFORME_FIRMADO);
        }
        Informe vigente = firmadas.get(firmadas.size() - 1);
        ResumenInforme resumen = resumen(vigente)
                .orElseThrow(() -> new IllegalStateException("Faltan los datos de la prueba de este informe"));
        return new InformeConsultado(resumen, vigente, firmadas.size());
    }

    @Override
    public ResultadoImagenes consultarImagenes(String idMedico, String idCita) {
        ResumenInforme resumen = consultarInforme(idMedico, idCita).resumen();
        Optional<EstudioImagen> estudio;
        try {
            estudio = risPacs.buscarEstudioDePrueba(resumen.idCita());
        } catch (PacsNoDisponibleException e) {
            return ResultadoImagenes.pacsNoDisponible(resumen);
        }
        if (estudio.isEmpty()) {
            return ResultadoImagenes.sinEstudio(resumen);
        }
        // El PACS es un sistema externo: no se muestran imágenes que no sean de esta prueba y de este paciente.
        EstudioImagen encontrado = estudio.get();
        if (!encontrado.idPaciente().equals(resumen.idPaciente())) {
            throw new IllegalStateException(ESTUDIO_DE_OTRO_PACIENTE);
        }
        if (!encontrado.idCita().equals(resumen.idCita())) {
            throw new IllegalStateException(ESTUDIO_DE_OTRA_PRUEBA);
        }
        return ResultadoImagenes.conEstudio(resumen, encontrado);
    }

    @Override
    public List<TipoPrueba> tiposDePrueba() {
        return catalogo.listarTipos();
    }

    private String comprobarMedico(String idMedico) {
        if (idMedico == null || idMedico.isBlank() || !controlAcceso.esMedicoAutorizado(idMedico.strip())) {
            throw new SecurityException(SIN_PERMISO);
        }
        return idMedico.strip();
    }

    private Cita pruebaDelMedico(String medico, String idCita) {
        if (idCita == null || idCita.isBlank()) {
            throw new IllegalArgumentException("Indique la cita de la prueba");
        }
        return citas.buscarPorId(idCita.strip())
                .filter(cita -> pacientes.esPacienteDelMedico(cita.getIdPaciente(), medico))
                .orElseThrow(() -> new SecurityException(PRUEBA_AJENA));
    }

    /** La última versión firmada de cada prueba (D-23); los borradores no se muestran nunca en el CU19. */
    private Map<String, Informe> vigentesPorCita() {
        Map<String, Informe> vigentes = new LinkedHashMap<>();
        for (Informe informe : informes.buscarTodos()) {
            if (informe.firmado()) {
                vigentes.merge(informe.idCita(), informe,
                        (uno, otro) -> uno.version() >= otro.version() ? uno : otro);
            }
        }
        return vigentes;
    }

    /**
     * Datos de la prueba del informe: la fecha es la de realización (CU20) y, si no consta, la de la cita. Vacío
     * si faltan la cita, la solicitud o el tipo de prueba, para que un dato incoherente no rompa el listado.
     */
    private Optional<ResumenInforme> resumen(Informe informe) {
        Optional<Cita> cita = citas.buscarPorId(informe.idCita());
        String idSolicitud = informe.idSolicitud() != null ? informe.idSolicitud()
                : cita.map(Cita::getIdSolicitud).orElse(null);
        Optional<SolicitudPruebaDiagnostica> solicitud = Optional.ofNullable(idSolicitud).flatMap(solicitudes::buscarPorId);
        Optional<TipoPrueba> tipo = solicitud.flatMap(s -> catalogo.buscarPorCodigo(s.codigoTipoPrueba()));
        Optional<LocalDateTime> fecha = realizaciones.buscarPorCita(informe.idCita())
                .map(RegistroRealizacion::fechaHora)
                .or(() -> cita.map(Cita::getFechaHora));
        if (cita.isEmpty() || tipo.isEmpty() || fecha.isEmpty()) {
            return Optional.empty();
        }
        String idPaciente = informe.idPaciente() != null ? informe.idPaciente() : cita.get().getIdPaciente();
        return Optional.of(new ResumenInforme(informe.idCita(), idPaciente,
                pacientes.buscarBaja(idPaciente).isPresent(), fecha.get(), tipo.get().codigo(), tipo.get().nombre(),
                tipo.get().modalidad(), informe.idInforme(), informe.version(), informe.idMedico(),
                informe.fechaFirma()));
    }
}

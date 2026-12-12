package es.uclm.esi.iso2.servidor.paciente.citas;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.IControlAccesoPaciente;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ConfirmacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.IConfirmacionCitaRepository;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;

/**
 * Implementación del CU01 sobre los modelos compartidos de citas, solicitudes y catálogo. No escribe nada: solo
 * lee (D-41).
 *
 * <p>Una cita es <em>próxima</em> si está programada o reprogramada y su hora todavía no ha llegado (según el
 * reloj del servidor); <em>realizada</em> si está {@code REALIZADA}; y <em>otra</em> si está cancelada o si su
 * hora ya pasó sin realizarse. El tipo de prueba sale de la solicitud de la cita y del catálogo, como en el CU07.
 * Como el sistema no tiene centros, el lugar es la sala o el equipo de la prueba, o el médico de la consulta.
 * Cada cita indica si el paciente la ha confirmado (CU02, D-45), según el registro de confirmaciones.</p>
 *
 * <p>Orden de las comprobaciones: paciente autorizado y filtro válido.</p>
 */
public class ConsultaCitasPacienteServiceImpl implements IConsultaCitasPacienteService {

    /** Tipo que se muestra en una consulta médica. */
    static final String CONSULTA = "Consulta médica";
    /** Tipo que se muestra si no se puede saber la prueba (cita sin solicitud o fuera del catálogo). */
    static final String PRUEBA_SIN_TIPO = "Prueba diagnóstica";
    /** Lugar que se muestra si la cita no tiene sala, equipo ni médico. */
    static final String SIN_LUGAR = "Por asignar";

    private static final Comparator<ResultadoCita> MAS_PROXIMA_PRIMERO =
            Comparator.comparing(ResultadoCita::fechaHora).thenComparing(ResultadoCita::idCita);
    private static final Comparator<ResultadoCita> MAS_RECIENTE_PRIMERO =
            Comparator.comparing(ResultadoCita::fechaHora).reversed().thenComparing(ResultadoCita::idCita);

    private final IControlAccesoPaciente controlAcceso;
    private final ICitaRepository citas;
    private final ISolicitudRepository solicitudes;
    private final ICatalogoPruebas catalogo;
    private final IConfirmacionCitaRepository confirmaciones;
    private final Clock reloj;

    /** Sin confirmaciones compartidas: ninguna cita sale confirmada salvo que se confirme en este registro. */
    public ConsultaCitasPacienteServiceImpl(IControlAccesoPaciente controlAcceso, ICitaRepository citas,
                                            ISolicitudRepository solicitudes, ICatalogoPruebas catalogo, Clock reloj) {
        this(controlAcceso, citas, solicitudes, catalogo, new ConfirmacionCitaRepositoryEnMemoria(), reloj);
    }

    public ConsultaCitasPacienteServiceImpl(IControlAccesoPaciente controlAcceso, ICitaRepository citas,
                                            ISolicitudRepository solicitudes, ICatalogoPruebas catalogo,
                                            IConfirmacionCitaRepository confirmaciones, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.catalogo = Objects.requireNonNull(catalogo, "El catálogo de pruebas es obligatorio");
        this.confirmaciones = Objects.requireNonNull(confirmaciones, "El registro de confirmaciones es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoCitasProgramadas consultarCitas(String idPaciente, FiltroCitas filtro) {
        // 1. Solo el propio paciente (CA1)
        if (!controlAcceso.esPaciente(idPaciente)) {
            throw new SecurityException("Solo un paciente identificado puede consultar sus citas.");
        }
        // 2. Filtro válido
        FiltroCitas criterios = filtro == null ? FiltroCitas.todas() : filtro;
        if (criterios.desde() != null && criterios.hasta() != null && criterios.desde().isAfter(criterios.hasta())) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'.");
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<Cita> suyas = citas.buscarPorPaciente(idPaciente).stream()
                .filter(cita -> cumple(cita, criterios))
                .toList();
        return new ResultadoCitasProgramadas(idPaciente,
                seleccionar(suyas, cita -> esProxima(cita, ahora), MAS_PROXIMA_PRIMERO),
                seleccionar(suyas, cita -> cita.getEstado() == EstadoCita.REALIZADA, MAS_RECIENTE_PRIMERO),
                seleccionar(suyas, cita -> cita.getEstado() != EstadoCita.REALIZADA && !esProxima(cita, ahora),
                        MAS_RECIENTE_PRIMERO));
    }

    private List<ResultadoCita> seleccionar(List<Cita> suyas, Predicate<Cita> condicion, Comparator<ResultadoCita> orden) {
        return suyas.stream().filter(condicion).map(this::resumen).sorted(orden).toList();
    }

    private static boolean esProxima(Cita cita, LocalDateTime ahora) {
        boolean pendiente = cita.getEstado() == EstadoCita.PROGRAMADA || cita.getEstado() == EstadoCita.REPROGRAMADA;
        return pendiente && !cita.getFechaHora().isBefore(ahora);
    }

    private static boolean cumple(Cita cita, FiltroCitas filtro) {
        LocalDate dia = cita.getFechaHora().toLocalDate();
        return (filtro.desde() == null || !dia.isBefore(filtro.desde()))
                && (filtro.hasta() == null || !dia.isAfter(filtro.hasta()))
                && (filtro.tipo() == null || cita.getTipo() == filtro.tipo())
                && (filtro.estado() == null || cita.getEstado() == filtro.estado());
    }

    private ResultadoCita resumen(Cita cita) {
        boolean confirmada = confirmaciones.buscarPorCita(cita.getId())
                .filter(confirmacion -> confirmacion.vigentePara(cita))
                .isPresent();
        return new ResultadoCita(cita.getId(), cita.getFechaHora(), cita.getTipo(), tipoDePrueba(cita), lugar(cita),
                cita.getEstado(), confirmada);
    }

    private String tipoDePrueba(Cita cita) {
        if (cita.getTipo() == TipoCita.CONSULTA) {
            return CONSULTA;
        }
        return Optional.ofNullable(cita.getIdSolicitud())
                .flatMap(solicitudes::buscarPorId)
                .flatMap(solicitud -> catalogo.buscarPorCodigo(solicitud.codigoTipoPrueba()))
                .map(TipoPrueba::nombre)
                .orElse(PRUEBA_SIN_TIPO);
    }

    /** Una consulta siempre tiene médico (lo exige {@link Cita}); una prueba puede no tener sala todavía. */
    private static String lugar(Cita cita) {
        if (cita.getTipo() == TipoCita.CONSULTA) {
            return "Consulta del médico " + cita.getIdDoctor();
        }
        return cita.getIdSalaOEquipo() == null ? SIN_LUGAR : "Sala o equipo " + cita.getIdSalaOEquipo();
    }
}

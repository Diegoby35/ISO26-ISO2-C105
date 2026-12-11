package es.uclm.esi.iso2.servidor.paciente.cambios;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.IControlAccesoPaciente;

/**
 * Lógica del CU03 (D-48). Lee el modelo compartido de citas sin cambiarlo y guarda las peticiones en su propio
 * registro, aparte de las cancelaciones (CU04, CU26), para conservar la demanda del paciente.
 *
 * <p>Se puede pedir el cambio de una cita del paciente que esté programada o reprogramada, que todavía no haya
 * llegado y que no tenga ya una solicitud pendiente. Orden de las comprobaciones: paciente autorizado, datos
 * (cita, motivo y preferencias), cita del paciente y cita cambiable. Comprobar que no hay otra pendiente y
 * guardar se hace como una unidad, bloqueando el registro de solicitudes.</p>
 */
public class SolicitudCambioCitasServiceImpl implements ISolicitudCambioCitasService {

    /** Longitud máxima del motivo, igual que en el CU04 y el CU26. */
    public static final int MAX_MOTIVO = 500;
    /** Número máximo de opciones preferidas por solicitud. */
    public static final int MAX_PREFERENCIAS = 3;
    /** Lugar que se muestra si una prueba todavía no tiene sala ni equipo. */
    static final String SIN_LUGAR = "Por asignar";

    private final IControlAccesoPaciente controlAcceso;
    private final ICitaRepository citas;
    private final ISolicitudCambioRepository solicitudes;
    private final Clock reloj;

    public SolicitudCambioCitasServiceImpl(IControlAccesoPaciente controlAcceso, ICitaRepository citas,
                                           ISolicitudCambioRepository solicitudes, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El registro de solicitudes de cambio es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoAgendaCambios consultarAgenda(String idPaciente) {
        autorizar(idPaciente);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<CitaCambiable> pendientes = citas.buscarPorPaciente(idPaciente).stream()
                .filter(cita -> esPendiente(cita) && cita.getFechaHora().isAfter(ahora))
                .sorted(Comparator.comparing(Cita::getFechaHora).thenComparing(Cita::getId))
                .map(cita -> new CitaCambiable(cita.getId(), cita.getFechaHora(), cita.getTipo(), lugar(cita),
                        cita.getEstado(), solicitudes.buscarPendientePorCita(cita.getId()).isPresent()))
                .toList();
        List<ResultadoSolicitudCambio> suyas = solicitudes.buscarPorPaciente(idPaciente).stream()
                .map(solicitud -> ResultadoSolicitudCambio.desde(solicitud, null))
                .toList();
        return new ResultadoAgendaCambios(idPaciente, pendientes, suyas);
    }

    @Override
    public ResultadoSolicitudCambio solicitarCambio(String idPaciente, DatosSolicitudCambio datos) {
        // 1. Solo un paciente identificado
        autorizar(idPaciente);
        // 2. Datos completos y válidos
        if (datos == null) {
            throw new IllegalArgumentException("Indique la cita que quiere cambiar, el motivo y cuándo le vendría bien.");
        }
        String idCita = obligatorio(datos.idCita(), "Indique la cita que quiere cambiar.");
        String motivo = obligatorio(datos.motivo(), "Indique el motivo del cambio.");
        if (motivo.length() > MAX_MOTIVO) {
            throw new IllegalArgumentException("El motivo no puede superar los " + MAX_MOTIVO + " caracteres.");
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<PreferenciaCambio> preferencias = preferenciasValidas(datos.preferencias(), ahora.toLocalDate());
        synchronized (solicitudes) {
            // 3. La cita es suya: una que no existe y una de otro paciente dan el mismo error (D-39)
            Cita cita = citas.buscarPorId(idCita)
                    .filter(c -> idPaciente.equals(c.getIdPaciente()))
                    .orElseThrow(() -> new SecurityException("La cita no existe o no es suya."));
            // 4. La cita se puede cambiar
            if (cita.getEstado() == EstadoCita.CANCELADA) {
                throw new IllegalStateException("La cita está cancelada; si la necesita, tendrá que pedir una nueva.");
            }
            if (cita.getEstado() == EstadoCita.REALIZADA) {
                throw new IllegalStateException("La cita ya se ha realizado y no se puede cambiar.");
            }
            if (!cita.getFechaHora().isAfter(ahora)) {
                throw new IllegalStateException("La cita ya ha pasado; solo se puede pedir el cambio de citas futuras.");
            }
            if (solicitudes.buscarPendientePorCita(cita.getId()).isPresent()) {
                throw new IllegalStateException("Ya ha pedido el cambio de esta cita y está pendiente de revisar.");
            }
            SolicitudCambioCita solicitud = solicitudes.anadir(new SolicitudCambioCita(
                    "CAMB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT), cita.getId(),
                    idPaciente, cita.getFechaHora(), motivo, preferencias, ahora, EstadoSolicitudCambio.PENDIENTE));
            return ResultadoSolicitudCambio.desde(solicitud, "Su solicitud de cambio ha quedado registrada. Su cita "
                    + "sigue como estaba hasta que Admisión la revise; podrá ver aquí cómo va.");
        }
    }

    /** Entre 1 y {@value #MAX_PREFERENCIAS}, cada una con día y franja, el día posterior a hoy y sin repetir. */
    private static List<PreferenciaCambio> preferenciasValidas(List<PreferenciaCambio> preferencias, LocalDate hoy) {
        if (preferencias == null || preferencias.isEmpty()) {
            throw new IllegalArgumentException("Indique al menos una opción preferida para la nueva cita.");
        }
        if (preferencias.size() > MAX_PREFERENCIAS) {
            throw new IllegalArgumentException("Puede indicar como máximo " + MAX_PREFERENCIAS + " opciones preferidas.");
        }
        List<PreferenciaCambio> validas = new ArrayList<>();
        Set<PreferenciaCambio> vistas = new HashSet<>();
        for (PreferenciaCambio preferencia : preferencias) {
            if (preferencia == null || preferencia.fecha() == null || preferencia.franja() == null) {
                throw new IllegalArgumentException("Cada opción preferida necesita un día y una franja.");
            }
            if (!preferencia.fecha().isAfter(hoy)) {
                throw new IllegalArgumentException("Las opciones preferidas tienen que ser de mañana en adelante.");
            }
            if (!vistas.add(preferencia)) {
                throw new IllegalArgumentException("Ha repetido una opción preferida.");
            }
            validas.add(preferencia);
        }
        return validas;
    }

    /** Igual que en el CU01 y el CU02: una consulta siempre tiene médico; una prueba puede no tener sala. */
    private static String lugar(Cita cita) {
        if (cita.getTipo() == TipoCita.CONSULTA) {
            return "Consulta del médico " + cita.getIdDoctor();
        }
        return cita.getIdSalaOEquipo() == null ? SIN_LUGAR : "Sala o equipo " + cita.getIdSalaOEquipo();
    }

    private static boolean esPendiente(Cita cita) {
        return cita.getEstado() == EstadoCita.PROGRAMADA || cita.getEstado() == EstadoCita.REPROGRAMADA;
    }

    private void autorizar(String idPaciente) {
        if (!controlAcceso.esPaciente(idPaciente)) {
            throw new SecurityException("Solo un paciente identificado puede consultar sus citas y pedir cambios.");
        }
    }

    private static String obligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip();
    }
}

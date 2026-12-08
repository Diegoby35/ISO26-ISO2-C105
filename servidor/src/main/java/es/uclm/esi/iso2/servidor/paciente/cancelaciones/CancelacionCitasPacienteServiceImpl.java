package es.uclm.esi.iso2.servidor.paciente.cancelaciones;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.cancelacion.CancelacionCita;
import es.uclm.esi.iso2.servidor.cancelacion.ICancelacionRepository;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.paciente.IControlAccesoPaciente;

/**
 * Lógica del CU04 (D-40). Reutiliza el modelo compartido de citas y el registro de cancelaciones del CU26
 * (D-32), con origen {@link OrigenCancelacion#PACIENTE}, y el control de acceso del paciente del CU07 (D-39).
 * La cita no se borra (D-12): pasa a {@code CANCELADA}, deja de contar en las comprobaciones de solapamiento
 * (su hueco queda libre) y los recordatorios del CU05 la descartan por su estado.
 *
 * <p>Orden de las comprobaciones: paciente autorizado, datos, cita del paciente y cita cancelable. Comprobar el
 * estado y cancelar se hace como una unidad, bloqueando el repositorio de citas compartido como el CU20 y el
 * CU21, para que dos peticiones a la vez no registren dos cancelaciones.</p>
 */
public class CancelacionCitasPacienteServiceImpl implements ICancelacionCitasPacienteService {

    /** Longitud máxima del motivo, igual que en el CU26 y el CU28. */
    public static final int MAX_MOTIVO = 500;

    private final IControlAccesoPaciente controlAcceso;
    private final ICitaRepository citas;
    private final ICancelacionRepository cancelaciones;
    private final Clock reloj;

    public CancelacionCitasPacienteServiceImpl(IControlAccesoPaciente controlAcceso, ICitaRepository citas,
                                               ICancelacionRepository cancelaciones, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.cancelaciones = Objects.requireNonNull(cancelaciones, "El registro de cancelaciones es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoAgendaPaciente consultarAgenda(String idPaciente) {
        autorizar(idPaciente);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<ResultadoCitaPaciente> pendientes = citas.buscarPorPaciente(idPaciente).stream()
                .filter(cita -> esActiva(cita) && cita.getFechaHora().isAfter(ahora))
                .sorted(Comparator.comparing(Cita::getFechaHora).thenComparing(Cita::getId))
                .map(ResultadoCitaPaciente::desde)
                .toList();
        List<ResultadoSolicitudCancelacion> canceladas = cancelaciones.buscarPorPaciente(idPaciente).stream()
                .sorted(Comparator.comparing(CancelacionCita::fechaHoraCancelacion).reversed()
                        .thenComparing(CancelacionCita::idCita))
                .map(cancelacion -> ResultadoSolicitudCancelacion.desde(cancelacion, null))
                .toList();
        return new ResultadoAgendaPaciente(idPaciente, pendientes, canceladas);
    }

    @Override
    public ResultadoSolicitudCancelacion solicitarCancelacion(String idPaciente, DatosSolicitudCancelacion datos) {
        autorizar(idPaciente);
        if (datos == null) {
            throw new IllegalArgumentException("Indique la cita que quiere cancelar y el motivo.");
        }
        String idCita = obligatorio(datos.idCita(), "Indique la cita que quiere cancelar.");
        String motivo = obligatorio(datos.motivo(), "Indique el motivo de la cancelación.");
        if (motivo.length() > MAX_MOTIVO) {
            throw new IllegalArgumentException("El motivo no puede superar los " + MAX_MOTIVO + " caracteres.");
        }
        synchronized (citas) {
            // Una cita que no existe y una de otro paciente dan el mismo error, sin identificadores (D-39)
            Cita cita = citas.buscarPorId(idCita)
                    .filter(c -> idPaciente.equals(c.getIdPaciente()))
                    .orElseThrow(() -> new SecurityException("La cita no existe o no es suya."));
            LocalDateTime ahora = LocalDateTime.now(reloj);
            if (cita.getEstado() == EstadoCita.CANCELADA) {
                throw new IllegalStateException("La cita ya estaba cancelada.");
            }
            if (cita.getEstado() == EstadoCita.REALIZADA) {
                throw new IllegalStateException("La cita ya se ha realizado y no se puede cancelar.");
            }
            if (!cita.getFechaHora().isAfter(ahora)) {
                throw new IllegalStateException("La cita ya ha pasado; solo se pueden cancelar citas futuras.");
            }
            cita.cancelar();
            citas.guardar(cita);
            CancelacionCita cancelacion = cancelaciones.anadir(new CancelacionCita(
                    "CAN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT),
                    cita.getId(), idPaciente, cita.getFechaHora(), ahora, idPaciente, OrigenCancelacion.PACIENTE,
                    motivo));
            return ResultadoSolicitudCancelacion.desde(cancelacion,
                    "Su cita ha quedado cancelada. Ya no aparece entre sus citas pendientes y no recibirá "
                            + "recordatorios de ella.");
        }
    }

    private void autorizar(String idPaciente) {
        if (!controlAcceso.esPaciente(idPaciente)) {
            throw new SecurityException("Solo un paciente identificado puede consultar y cancelar sus citas.");
        }
    }

    private static boolean esActiva(Cita cita) {
        return cita.getEstado() == EstadoCita.PROGRAMADA || cita.getEstado() == EstadoCita.REPROGRAMADA;
    }

    private static String obligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip();
    }
}

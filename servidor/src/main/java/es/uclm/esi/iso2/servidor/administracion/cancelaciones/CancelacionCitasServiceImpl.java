package es.uclm.esi.iso2.servidor.administracion.cancelaciones;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionCita;
import es.uclm.esi.iso2.servidor.cancelacion.ICancelacionRepository;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;

/**
 * Lógica del CU26 (D-32). Reutiliza el modelo compartido {@code cita} y el control de acceso del administrativo
 * del CU25: la cita no se borra (D-12), se marca {@code CANCELADA} con {@link Cita#cancelar()} y se guarda un
 * {@link CancelacionCita} con el motivo. Como las comprobaciones de solapamiento solo cuentan las citas
 * programadas o reprogramadas, el hueco queda libre para otra cita (CU25) o para las agendas (CU16).
 */
public class CancelacionCitasServiceImpl implements ICancelacionCitasService {

    /** Longitud máxima del motivo, igual que las observaciones de la lista de espera (CU28). */
    public static final int MAX_MOTIVO = 500;

    private final ICitaRepository citas;
    private final ICancelacionRepository cancelaciones;
    private final IControlAccesoAdministrativo controlAcceso;
    private final Clock reloj;

    public CancelacionCitasServiceImpl(ICitaRepository citas, ICancelacionRepository cancelaciones,
                                       IControlAccesoAdministrativo controlAcceso, Clock reloj) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.cancelaciones = Objects.requireNonNull(cancelaciones, "El registro de cancelaciones es obligatorio");
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoCitasPaciente consultarCitasPaciente(String idAdministrativo, String idPaciente) {
        validarAdministrativo(idAdministrativo);
        String paciente = obligatorio(idPaciente, "El identificador del paciente es obligatorio");
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<ResultadoCitaCancelable> cancelables = citas.buscarPorPaciente(paciente).stream()
                .filter(c -> esActiva(c) && c.getFechaHora().isAfter(ahora))
                .sorted(Comparator.comparing(Cita::getFechaHora))
                .map(ResultadoCitaCancelable::desde)
                .toList();
        List<ResultadoCancelacion> historial = cancelaciones.buscarPorPaciente(paciente).stream()
                .map(c -> ResultadoCancelacion.desde(c, null))
                .toList();
        return new ResultadoCitasPaciente(paciente, cancelables, historial);
    }

    @Override
    public ResultadoCancelacion cancelarCita(String idAdministrativo, DatosCancelacion datos) {
        String administrativo = validarAdministrativo(idAdministrativo);
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de la cancelación son obligatorios");
        }
        String idCita = obligatorio(datos.idCita(), "El identificador de la cita es obligatorio");
        String motivo = obligatorio(datos.motivo(), "El motivo de la cancelación es obligatorio");
        if (motivo.length() > MAX_MOTIVO) {
            throw new IllegalArgumentException("El motivo no puede superar los " + MAX_MOTIVO + " caracteres");
        }
        Cita cita = citas.buscarPorId(idCita)
                .orElseThrow(() -> new IllegalArgumentException("No existe ninguna cita con el identificador " + idCita));

        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (cita.getEstado() == EstadoCita.CANCELADA) {
            throw new IllegalStateException("La cita " + idCita + " ya estaba cancelada");
        }
        if (cita.getEstado() == EstadoCita.REALIZADA) {
            throw new IllegalStateException("La cita " + idCita + " ya se ha realizado y no se puede cancelar");
        }
        if (!cita.getFechaHora().isAfter(ahora)) {
            throw new IllegalStateException("La cita " + idCita + " ya ha pasado; solo se cancelan citas futuras");
        }

        cita.cancelar();
        citas.guardar(cita);
        CancelacionCita cancelacion = cancelaciones.anadir(new CancelacionCita(
                "CAN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT),
                cita.getId(), cita.getIdPaciente(), cita.getFechaHora(), ahora,
                administrativo, OrigenCancelacion.ADMINISTRATIVO, motivo));
        return ResultadoCancelacion.desde(cancelacion,
                "Cita " + cita.getId() + " cancelada. Su hueco queda libre para otra cita.");
    }

    private String validarAdministrativo(String idAdministrativo) {
        if (idAdministrativo == null || idAdministrativo.isBlank()
                || !controlAcceso.esAdministrativo(idAdministrativo.strip())) {
            throw new SecurityException("Acceso denegado: solo el personal administrativo puede cancelar citas");
        }
        return idAdministrativo.strip();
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

package es.uclm.esi.iso2.servidor.cita;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entidad de dominio que representa una Cita (de consulta o de prueba diagnóstica).
 * Satisface los criterios del CU25 (D-12):
 * - Variación de campos según el tipo de cita (CA1).
 * - Ciclo de vida y preservación para el historial clínico (CA2).
 * - Restricciones de reprogramación exclusivas a fecha y hora (CA3).
 */
public class Cita {

    private final String id;
    private final String idPaciente;
    private final TipoCita tipo;
    private final String idDoctor;
    private final String idSalaOEquipo;
    private LocalDateTime fechaHora;
    private EstadoCita estado;
    private final String idSolicitud;

    public Cita(String id, String idPaciente, TipoCita tipo, String idDoctor, String idSalaOEquipo, LocalDateTime fechaHora) {
        this(id, idPaciente, tipo, idDoctor, idSalaOEquipo, fechaHora, EstadoCita.PROGRAMADA);
    }

    public Cita(String id, String idPaciente, TipoCita tipo, String idDoctor, String idSalaOEquipo, LocalDateTime fechaHora, EstadoCita estado) {
        this(id, idPaciente, tipo, idDoctor, idSalaOEquipo, fechaHora, estado, null);
    }

    /**
     * Cita vinculada a la solicitud de prueba de la que procede (D-20). El identificador de la solicitud es
     * opcional: las citas de CONSULTA no tienen solicitud. Con él, el CU20 sabe qué tipo de prueba se
     * realiza y hace avanzar la solicitud (D-10).
     */
    public Cita(String id, String idPaciente, TipoCita tipo, String idDoctor, String idSalaOEquipo, LocalDateTime fechaHora,
                EstadoCita estado, String idSolicitud) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador de la cita no puede ser nulo ni vacío");
        }
        if (idPaciente == null || idPaciente.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del paciente es obligatorio");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de cita es obligatorio");
        }
        if (fechaHora == null) {
            throw new IllegalArgumentException("La fecha y hora de la cita es obligatoria");
        }
        if (tipo == TipoCita.CONSULTA && (idDoctor == null || idDoctor.trim().isEmpty())) {
            throw new IllegalArgumentException("Las citas de tipo CONSULTA requieren asignar obligatoriamente un doctor");
        }

        this.id = id.trim();
        this.idPaciente = idPaciente.trim();
        this.tipo = tipo;
        this.idDoctor = (idDoctor != null && !idDoctor.trim().isEmpty()) ? idDoctor.trim() : null;
        this.idSalaOEquipo = (idSalaOEquipo != null && !idSalaOEquipo.trim().isEmpty()) ? idSalaOEquipo.trim() : null;
        this.fechaHora = fechaHora;
        this.estado = (estado != null) ? estado : EstadoCita.PROGRAMADA;
        this.idSolicitud = (idSolicitud != null && !idSolicitud.trim().isEmpty()) ? idSolicitud.trim() : null;
    }

    /**
     * Reprograma la cita asignándole una nueva fecha y hora.
     * Solo permite modificar fecha y hora (CA3). Paciente, doctor y tipo son inmutables.
     */
    public void reprogramar(LocalDateTime nuevaFechaHora) {
        if (nuevaFechaHora == null) {
            throw new IllegalArgumentException("La nueva fecha y hora no puede ser nula");
        }
        if (this.estado == EstadoCita.REALIZADA) {
            throw new IllegalStateException("No se puede reprogramar una cita que ya ha tenido lugar (REALIZADA)");
        }
        if (this.estado == EstadoCita.CANCELADA) {
            throw new IllegalStateException("No se puede reprogramar una cita que ha sido cancelada");
        }
        this.fechaHora = nuevaFechaHora;
        this.estado = EstadoCita.REPROGRAMADA;
    }

    /**
     * Marca la cita como realizada cuando tiene lugar (CA2).
     */
    public void marcarRealizada() {
        if (this.estado == EstadoCita.CANCELADA) {
            throw new IllegalStateException("No se puede realizar una cita cancelada");
        }
        if (this.estado == EstadoCita.REALIZADA) {
            throw new IllegalStateException("La cita ya fue marcada como realizada anteriormente");
        }
        this.estado = EstadoCita.REALIZADA;
    }

    /**
     * Cancela la cita.
     */
    public void cancelar() {
        if (this.estado == EstadoCita.REALIZADA) {
            throw new IllegalStateException("No se puede cancelar una cita que ya ha sido realizada");
        }
        this.estado = EstadoCita.CANCELADA;
    }

    public String getId() {
        return id;
    }

    public String getIdPaciente() {
        return idPaciente;
    }

    public TipoCita getTipo() {
        return tipo;
    }

    public String getIdDoctor() {
        return idDoctor;
    }

    public String getIdSalaOEquipo() {
        return idSalaOEquipo;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    /** Solicitud de prueba de la que procede la cita; null si no tiene (por ejemplo, una consulta). */
    public String getIdSolicitud() {
        return idSolicitud;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Cita cita = (Cita) o;
        return Objects.equals(id, cita.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Cita{" +
                "id='" + id + '\'' +
                ", idPaciente='" + idPaciente + '\'' +
                ", tipo=" + tipo +
                ", idDoctor='" + idDoctor + '\'' +
                ", idSalaOEquipo='" + idSalaOEquipo + '\'' +
                ", fechaHora=" + fechaHora +
                ", estado=" + estado +
                ", idSolicitud='" + idSolicitud + '\'' +
                '}';
    }
}

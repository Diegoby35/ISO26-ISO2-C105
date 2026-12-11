package es.uclm.esi.iso2.servidor.paciente.cambios;

/**
 * Estado de una solicitud de cambio de cita (CU03, D-48). El paciente solo crea solicitudes {@link #PENDIENTE};
 * los demás estados los pondrá Admisión cuando se implemente su gestión (pendiente del equipo).
 */
public enum EstadoSolicitudCambio {
    /** Registrada, a la espera de que la revise Admisión. */
    PENDIENTE("Pendiente de revisar"),
    /** Admisión ha cambiado la cita (CU25). */
    ATENDIDA("Atendida"),
    /** Admisión no ha podido o no ha querido cambiarla. */
    RECHAZADA("Rechazada");

    private final String etiqueta;

    EstadoSolicitudCambio(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    /** @return texto para mostrar al paciente */
    public String etiqueta() {
        return etiqueta;
    }
}

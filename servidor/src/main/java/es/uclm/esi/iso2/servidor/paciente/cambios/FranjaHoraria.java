package es.uclm.esi.iso2.servidor.paciente.cambios;

/**
 * Franja del día que el paciente prefiere para la nueva cita (CU03, D-48). Es orientativa: Admisión la usa para
 * buscar hueco, no reserva nada.
 */
public enum FranjaHoraria {
    MANANA("Mañana"),
    TARDE("Tarde"),
    INDIFERENTE("Cualquier hora");

    private final String etiqueta;

    FranjaHoraria(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    /** @return texto para mostrar al paciente */
    public String etiqueta() {
        return etiqueta;
    }
}

package es.uclm.esi.iso2.servidor.incidencia;

/**
 * Estado de una incidencia comunicada por un paciente (CU08, D-53): se comunica {@link #ABIERTA} y Admisión la
 * pasa a {@link #CERRADA} cuando la resuelve. Una incidencia cerrada no se reabre; si el problema sigue, el paciente
 * comunica otra.
 */
public enum EstadoIncidencia {
    ABIERTA("Abierta"),
    CERRADA("Cerrada");

    private final String etiqueta;

    EstadoIncidencia(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    /** Texto para mostrar en pantalla. */
    public String etiqueta() {
        return etiqueta;
    }
}

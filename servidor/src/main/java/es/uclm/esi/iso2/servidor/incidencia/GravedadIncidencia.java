package es.uclm.esi.iso2.servidor.incidencia;

/**
 * Gravedad de una incidencia de una prueba (CU21, D-35): cuánto afecta al paciente o a la prueba. Es una escala
 * propia, distinta de la prioridad de las solicitudes (D-10), que decidió la responsable del CU con el equipo.
 */
public enum GravedadIncidencia {
    /** No afecta al paciente ni al resultado de la prueba (por ejemplo, un pequeño retraso). */
    LEVE,
    /** Obliga a modificar la prueba o retrasarla, sin daño para el paciente. */
    MODERADA,
    /** Impide hacer la prueba o afecta al paciente, que necesita atención. */
    GRAVE,
    /** Pone en riesgo al paciente (por ejemplo, una reacción grave al contraste); admisión debe verla enseguida. */
    CRITICA
}

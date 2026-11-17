package es.uclm.esi.iso2.servidor.cita;

/**
 * Estados del ciclo de vida de una cita médica o de prueba diagnóstica.
 * D-12: Las citas REALIZADA no se eliminan físicamente del repositorio para conservar el historial clínico.
 */
public enum EstadoCita {
    PROGRAMADA,
    REPROGRAMADA,
    REALIZADA,
    CANCELADA
}

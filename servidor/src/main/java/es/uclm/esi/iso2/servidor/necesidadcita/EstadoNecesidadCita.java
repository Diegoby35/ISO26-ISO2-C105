package es.uclm.esi.iso2.servidor.necesidadcita;

/**
 * Estado de una necesidad de cita de seguimiento (CU13, D-34). Nace {@code PENDIENTE} de asignación y pasa a
 * {@code ASIGNADA} cuando admisión la convierte en una cita (CU25). Nunca se borra (D-12).
 */
public enum EstadoNecesidadCita {
    PENDIENTE,
    ASIGNADA
}

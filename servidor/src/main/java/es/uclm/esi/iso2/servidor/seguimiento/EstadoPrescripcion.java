package es.uclm.esi.iso2.servidor.seguimiento;

/**
 * Estado de una prescripción de seguimiento (CU12, D-28). Se crea {@code ACTIVA}: es la que alimenta las
 * futuras necesidades de cita. Pasará a {@code FINALIZADA} con el caso de uso que cierre el seguimiento
 * (pendiente del equipo); nunca se borra, por la trazabilidad clínica (D-12).
 */
public enum EstadoPrescripcion {
    ACTIVA,
    FINALIZADA
}

package es.uclm.esi.iso2.servidor.cancelacion;

/**
 * Quién pidió la cancelación de una cita (D-30): el personal administrativo (CU26) o el propio paciente (CU04).
 */
public enum OrigenCancelacion {
    ADMINISTRATIVO,
    PACIENTE
}

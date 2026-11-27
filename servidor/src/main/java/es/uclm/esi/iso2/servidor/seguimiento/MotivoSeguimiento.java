package es.uclm.esi.iso2.servidor.seguimiento;

/**
 * Motivo clínico del seguimiento, con los ejemplos de la issue #49 (CU12). Los tipos definitivos los
 * fijará la validación clínica; mientras, {@code OTRO} obliga a explicar el motivo en las observaciones (D-28).
 */
public enum MotivoSeguimiento {
    CONTROL_NODULOS,
    REVISION_ONCOLOGICA,
    CRIBADO,
    OTRO
}

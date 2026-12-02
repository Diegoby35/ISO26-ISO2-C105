package es.uclm.esi.iso2.servidor.incidencia;

/** Tipo de una incidencia ocurrida durante una prueba diagnóstica, según la RF21 (CU21, D-35). */
public enum TipoIncidencia {
    /** Problema del equipo, de la sala o del sistema. */
    TECNICA,
    /** Problema clínico durante la prueba (por ejemplo, una reacción al contraste). */
    CLINICA,
    /** Problema causado por el paciente (por ejemplo, no se presenta o no colabora). */
    PACIENTE
}

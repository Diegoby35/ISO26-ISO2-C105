package es.uclm.esi.iso2.servidor.auditoria;

/**
 * Tipos de dato clínico de un paciente cuyo acceso se audita (CU35, D-22): solicitudes de prueba
 * diagnóstica, citas, informes, fichas de paciente y prescripciones de seguimiento. La ficha es un dato
 * administrativo, pero identifica al paciente, así que sus accesos también se trazan (CU23). La prescripción
 * de seguimiento la crea el médico en el CU12 (D-28) y la incidencia de una prueba, en el CU21 (D-35). Las
 * imágenes se auditarán cuando exista su caso de uso.
 */
public enum TipoRecursoClinico {
    SOLICITUD_PRUEBA,
    CITA,
    INFORME,
    FICHA_PACIENTE,
    PRESCRIPCION_SEGUIMIENTO,
    LISTA_ESPERA,
    INCIDENCIA_PRUEBA
}

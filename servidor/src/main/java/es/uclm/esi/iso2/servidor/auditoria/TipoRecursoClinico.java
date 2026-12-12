package es.uclm.esi.iso2.servidor.auditoria;

/**
 * Tipos de dato clínico de un paciente cuyo acceso se audita (CU35, D-22): solicitudes de prueba
 * diagnóstica, citas, informes, fichas de paciente y prescripciones de seguimiento. La ficha es un dato
 * administrativo, pero identifica al paciente, así que sus accesos también se trazan (CU23). La prescripción
 * de seguimiento la crea el médico en el CU12 (D-28), la necesidad de cita de seguimiento la genera el
 * sistema en el CU13 (D-34) y la incidencia de una prueba la registra el médico en el CU21 (D-35). Las
 * imágenes se auditarán cuando exista su caso de uso.
 */
public enum TipoRecursoClinico {
    SOLICITUD_PRUEBA,
    CITA,
    INFORME,
    FICHA_PACIENTE,
    PRESCRIPCION_SEGUIMIENTO,
    LISTA_ESPERA,
    NECESIDAD_CITA,
    INCIDENCIA_PRUEBA,
    NOTIFICACION_CITA,
    /** Estudio de imagen del RIS/PACS consultado desde un informe (CU19, D-42). */
    ESTUDIO_IMAGEN,
    /** Aviso al paciente de que tiene un informe disponible (CU06, D-49). */
    AVISO_INFORME,
    /** Incidencia que comunica un paciente sobre una de sus citas y que gestiona Admisión (CU08, D-53). */
    INCIDENCIA_PACIENTE
}

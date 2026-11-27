package es.uclm.esi.iso2.servidor.auditoria;

/**
 * Tipos de dato clínico de un paciente cuyo acceso se audita (CU35, D-22): solicitudes de prueba
 * diagnóstica, citas, informes y fichas de paciente. La ficha es un dato administrativo, pero identifica al
 * paciente, así que sus accesos también se trazan (CU23). Las imágenes se auditarán cuando exista su caso de uso.
 */
public enum TipoRecursoClinico {
    SOLICITUD_PRUEBA,
    CITA,
    INFORME,
    FICHA_PACIENTE
}

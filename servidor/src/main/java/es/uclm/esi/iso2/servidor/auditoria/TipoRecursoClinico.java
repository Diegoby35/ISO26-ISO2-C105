package es.uclm.esi.iso2.servidor.auditoria;

/**
 * Tipos de dato clínico de un paciente cuyo acceso se audita (CU35, D-20): solicitudes de prueba
 * diagnóstica, citas e informes. Los informes y las imágenes se auditarán cuando exista su caso de uso.
 */
public enum TipoRecursoClinico {
    SOLICITUD_PRUEBA,
    CITA,
    INFORME
}

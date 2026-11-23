package es.uclm.esi.iso2.servidor.auditoria;

/**
 * Operaciones sobre datos clínicos que se auditan (CU35, D-22): las que enumera el criterio de
 * aceptación (visualización, descarga, creación y modificación). Un borrado lógico, como cancelar una
 * cita o eliminar una solicitud pendiente, se audita como MODIFICAR, porque el dato no desaparece (D-12).
 */
public enum OperacionClinica {
    CONSULTAR,
    DESCARGAR,
    CREAR,
    MODIFICAR
}

package es.uclm.esi.iso2.servidor.medico.informes;

/**
 * Contenido del informe que envía el cliente al guardar un borrador (CU18, D-23). Cualquier apartado puede
 * venir vacío mientras sea borrador; para firmar hacen falta los tres.
 *
 * @param idCita          cita de la prueba que se informa
 * @param hallazgos       hallazgos de la prueba
 * @param conclusion      conclusión
 * @param recomendaciones recomendaciones
 */
public record DatosInforme(
        String idCita,
        String hallazgos,
        String conclusion,
        String recomendaciones) {
}

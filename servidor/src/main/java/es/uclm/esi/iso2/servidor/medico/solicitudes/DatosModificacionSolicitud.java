package es.uclm.esi.iso2.servidor.medico.solicitudes;

import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Datos que envía el cliente al modificar una solicitud pendiente (CU14, D-19). Son los mismos campos
 * que el médico rellena al crearla en el CU11, salvo el paciente: cambiar de paciente sería otra solicitud.
 *
 * @param idSolicitud       solicitud que se modifica
 * @param codigoTipoPrueba  nuevo código del tipo de prueba en el catálogo
 * @param indicacionClinica nuevo motivo clínico
 * @param justificacion     nueva justificación
 * @param prioridad         nueva prioridad
 */
public record DatosModificacionSolicitud(
        String idSolicitud,
        String codigoTipoPrueba,
        String indicacionClinica,
        String justificacion,
        Prioridad prioridad) {
}

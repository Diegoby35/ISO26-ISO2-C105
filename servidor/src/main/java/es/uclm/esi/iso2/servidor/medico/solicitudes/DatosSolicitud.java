package es.uclm.esi.iso2.servidor.medico.solicitudes;

import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Datos que envía el cliente al solicitar una prueba diagnóstica.
 *
 * @param idPaciente        paciente para el que se pide la prueba
 * @param codigoTipoPrueba  código del tipo de prueba en el catálogo
 * @param indicacionClinica motivo clínico de la petición
 * @param justificacion     justificación de la prueba
 * @param prioridad         urgente, preferente u ordinaria
 */
public record DatosSolicitud(
        String idPaciente,
        String codigoTipoPrueba,
        String indicacionClinica,
        String justificacion,
        Prioridad prioridad) {
}

package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.time.LocalDateTime;

import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Solicitud tal y como la ve su médico prescriptor en el CU14. Solo se devuelve al médico que la
 * prescribió, que ya conoce al paciente (D-05).
 *
 * @param idSolicitud       identificador de la solicitud
 * @param idPaciente        paciente para el que se pidió
 * @param codigoTipoPrueba  código del tipo de prueba
 * @param nombreTipoPrueba  nombre del tipo de prueba en el catálogo (el código si ya no está)
 * @param indicacionClinica motivo clínico
 * @param justificacion     justificación
 * @param prioridad         prioridad clínica
 * @param fechaSolicitud    fecha y hora en que se registró
 * @param estado            estado vigente
 * @param gestionable       si el médico todavía puede modificarla o eliminarla (lo decide el servidor)
 */
public record ResultadoGestionSolicitud(
        String idSolicitud,
        String idPaciente,
        String codigoTipoPrueba,
        String nombreTipoPrueba,
        String indicacionClinica,
        String justificacion,
        Prioridad prioridad,
        LocalDateTime fechaSolicitud,
        EstadoSolicitud estado,
        boolean gestionable) {
}

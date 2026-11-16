package es.uclm.esi.iso2.servidor.medico.solicitudes;

import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;

/**
 * Confirmación devuelta al cliente: identificador asignado, estado inicial y los requisitos
 * de la prueba (preparación, contraste, consentimiento, seguridad) para que el médico pueda
 * informar al paciente en el momento de la solicitud.
 */
public record ResultadoSolicitud(String idSolicitud, EstadoSolicitud estado, RequisitosPrueba requisitos) {
}

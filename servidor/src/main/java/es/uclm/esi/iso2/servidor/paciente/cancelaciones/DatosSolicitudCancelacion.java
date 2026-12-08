package es.uclm.esi.iso2.servidor.paciente.cancelaciones;

/**
 * Datos de la solicitud de cancelación del paciente (CU04). Se validan en el servicio.
 *
 * @param idCita cita que quiere cancelar
 * @param motivo motivo de la cancelación, obligatorio y de hasta 500 caracteres
 */
public record DatosSolicitudCancelacion(String idCita, String motivo) {
}

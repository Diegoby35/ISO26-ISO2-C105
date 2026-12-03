package es.uclm.esi.iso2.servidor.administracion.cancelaciones;

/**
 * Datos que envía el administrativo para cancelar una cita (CU26).
 *
 * @param idCita cita que se quiere cancelar
 * @param motivo motivo de la cancelación, obligatorio y de 500 caracteres como máximo
 */
public record DatosCancelacion(String idCita, String motivo) {
}

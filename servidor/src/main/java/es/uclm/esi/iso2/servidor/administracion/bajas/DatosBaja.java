package es.uclm.esi.iso2.servidor.administracion.bajas;

/**
 * Lo que envía el administrativo para dar de baja a un paciente (CU24), sin validar: lo valida el servidor.
 *
 * @param idPaciente paciente que se da de baja
 * @param motivo     motivo de la baja, obligatorio y de 500 caracteres como mucho
 */
public record DatosBaja(String idPaciente, String motivo) {
}

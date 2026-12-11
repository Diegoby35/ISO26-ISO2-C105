package es.uclm.esi.iso2.servidor.paciente.cambios;

import java.util.List;

/**
 * Lo que envía el paciente para pedir el cambio de una cita (CU03). La validación la hace el servicio.
 *
 * @param idCita       cita que quiere cambiar
 * @param motivo       motivo del cambio
 * @param preferencias nuevas opciones preferidas, en orden de preferencia (de 1 a {@link SolicitudCambioCitasServiceImpl#MAX_PREFERENCIAS})
 */
public record DatosSolicitudCambio(String idCita, String motivo, List<PreferenciaCambio> preferencias) {
}

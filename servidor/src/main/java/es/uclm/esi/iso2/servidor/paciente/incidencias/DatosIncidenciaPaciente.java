package es.uclm.esi.iso2.servidor.paciente.incidencias;

import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;

/**
 * Datos del formulario con el que el paciente comunica una incidencia (CU08). La fecha y el paciente no van aquí:
 * los pone el servidor.
 *
 * @param idCita      cita a la que se refiere
 * @param tipo        tipo de incidencia
 * @param descripcion lo que cuenta el paciente
 * @param claveEnvio  identificador de envío del formulario, para no comunicarla dos veces (D-35, D-53)
 */
public record DatosIncidenciaPaciente(String idCita, TipoIncidenciaPaciente tipo, String descripcion,
                                      String claveEnvio) {
}

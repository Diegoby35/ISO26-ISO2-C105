package es.uclm.esi.iso2.servidor.administracion.incidencias;

/**
 * Datos con los que Admisión cierra una incidencia (CU08). Quién la cierra y cuándo lo pone el servidor.
 *
 * @param idIncidencia incidencia que se cierra
 * @param respuesta    respuesta para el paciente
 */
public record DatosCierreIncidencia(String idIncidencia, String respuesta) {
}

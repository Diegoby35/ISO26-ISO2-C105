package es.uclm.esi.iso2.servidor.medico.incidencias;

import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;

/**
 * Datos que envía el cliente para registrar una incidencia (CU21, D-35). La fecha y el autor no van aquí: los
 * pone el servidor.
 *
 * @param idCita      cita de la prueba
 * @param tipo        técnica, clínica o del paciente; obligatorio
 * @param gravedad    leve, moderada, grave o crítica; obligatoria
 * @param descripcion qué ocurrió; obligatoria, hasta 1.000 caracteres
 * @param claveEnvio  identificador de envío que el servidor dio al abrir la prueba
 *                    ({@link ResultadoIncidencias#claveEnvio()}); obligatorio y de un solo uso, para que un doble
 *                    clic no registre la incidencia dos veces
 */
public record DatosIncidencia(String idCita, TipoIncidencia tipo, GravedadIncidencia gravedad, String descripcion,
                              String claveEnvio) {
}

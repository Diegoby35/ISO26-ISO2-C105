package es.uclm.esi.iso2.servidor.paciente.encuestas;

/**
 * Lo que envía el paciente al responder la encuesta de una prueba (CU09). La validación la hace el servicio.
 *
 * @param idPrueba   prueba realizada que valora
 * @param puntuacion puntuación de 1 a 5 (null si no la ha indicado)
 * @param comentario comentario opcional
 */
public record DatosEncuesta(String idPrueba, Integer puntuacion, String comentario) {
}

package es.uclm.esi.iso2.servidor.paciente.encuestas;

/**
 * CU09 - Responder encuesta de satisfacción (RF09). Tras una prueba realizada, el paciente la puntúa de 1 a 5 y,
 * si quiere, deja un comentario. La encuesta va vinculada a la prueba, no a una cita de consulta, y cada prueba
 * tiene una única respuesta (D-57).
 *
 * <p>El paciente se identifica con su propio identificador (SSO simulado, D-39), así que solo ve y valora sus
 * pruebas. Excepciones estándar: {@link SecurityException} si el usuario no es un paciente o la prueba no es suya,
 * {@link IllegalArgumentException} si faltan datos, no son válidos o la cita no es una prueba, e
 * {@link IllegalStateException} si la prueba no se ha realizado o ya tiene respuesta.</p>
 */
public interface IEncuestaSatisfaccionService {

    /**
     * Pruebas realizadas del paciente, de la más reciente a la más antigua, con su encuesta respondida o no.
     *
     * @param idPaciente paciente que consulta (es el usuario de la petición)
     * @return pruebas con su encuesta
     */
    ResultadoEncuestas consultarEncuestas(String idPaciente);

    /**
     * Registra la respuesta a la encuesta de una prueba realizada.
     *
     * @param idPaciente paciente que responde (es el usuario de la petición)
     * @param datos      prueba, puntuación y comentario opcional
     * @return la prueba con la respuesta registrada y la confirmación
     */
    ResultadoRespuestaEncuesta responder(String idPaciente, DatosEncuesta datos);
}

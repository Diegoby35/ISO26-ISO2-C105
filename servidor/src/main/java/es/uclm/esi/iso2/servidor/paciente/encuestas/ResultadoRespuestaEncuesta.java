package es.uclm.esi.iso2.servidor.paciente.encuestas;

import java.util.Objects;

/**
 * Resultado de responder una encuesta (CU09): la prueba con la respuesta ya registrada y la confirmación para el
 * paciente.
 *
 * @param prueba prueba valorada, con la respuesta
 * @param aviso  confirmación del registro
 */
public record ResultadoRespuestaEncuesta(PruebaEncuesta prueba, String aviso) {

    public ResultadoRespuestaEncuesta {
        Objects.requireNonNull(prueba, "La prueba es obligatoria");
        Objects.requireNonNull(aviso, "El aviso es obligatorio");
    }
}

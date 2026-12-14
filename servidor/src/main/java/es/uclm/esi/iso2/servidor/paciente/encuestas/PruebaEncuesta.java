package es.uclm.esi.iso2.servidor.paciente.encuestas;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Una prueba realizada del paciente con su encuesta (CU09): sin responder o con la respuesta que dio. Solo lleva
 * lo que el paciente necesita para reconocer la prueba, ninguna información clínica (D-05).
 *
 * @param idPrueba         prueba (su cita realizada)
 * @param tipoPrueba       nombre de la prueba en el catálogo, o un texto genérico si no se conoce
 * @param fechaRealizacion fecha en que se realizó (la que registró el médico, o la de la cita)
 * @param puntuacion       puntuación que dio, o null si no ha respondido
 * @param comentario       comentario que dejó, o null
 * @param respondidaEn     momento de la respuesta, o null si no ha respondido
 */
public record PruebaEncuesta(
        String idPrueba,
        String tipoPrueba,
        LocalDateTime fechaRealizacion,
        Integer puntuacion,
        String comentario,
        LocalDateTime respondidaEn) {

    public PruebaEncuesta {
        Objects.requireNonNull(idPrueba, "La prueba es obligatoria");
        Objects.requireNonNull(tipoPrueba, "El tipo de prueba es obligatorio");
        Objects.requireNonNull(fechaRealizacion, "La fecha de realización es obligatoria");
    }

    /** @return true si el paciente ya ha respondido la encuesta de esta prueba */
    public boolean respondida() {
        return respondidaEn != null;
    }
}

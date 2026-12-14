package es.uclm.esi.iso2.servidor.paciente.encuestas;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Respuesta del paciente a la encuesta de satisfacción de una prueba realizada (CU09, D-57). Va vinculada a la
 * prueba, no a una consulta: solo las pruebas diagnósticas realizadas tienen encuesta, y cada una tiene como mucho
 * una respuesta.
 *
 * @param idPrueba     prueba realizada (su cita de prueba diagnóstica en estado {@code REALIZADA}, como en el CU07)
 * @param idPaciente   paciente que responde (el de la prueba)
 * @param puntuacion   de {@link #PUNTUACION_MINIMA} a {@link #PUNTUACION_MAXIMA}
 * @param comentario   comentario opcional, o null
 * @param respondidaEn momento de la respuesta
 */
public record EncuestaSatisfaccion(
        String idPrueba,
        String idPaciente,
        int puntuacion,
        String comentario,
        LocalDateTime respondidaEn) {

    /** Puntuación más baja posible. */
    public static final int PUNTUACION_MINIMA = 1;
    /** Puntuación más alta posible. */
    public static final int PUNTUACION_MAXIMA = 5;

    public EncuestaSatisfaccion {
        Objects.requireNonNull(idPrueba, "La prueba es obligatoria");
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        Objects.requireNonNull(respondidaEn, "El momento de la respuesta es obligatorio");
        if (puntuacion < PUNTUACION_MINIMA || puntuacion > PUNTUACION_MAXIMA) {
            throw new IllegalArgumentException("La puntuación debe estar entre " + PUNTUACION_MINIMA + " y "
                    + PUNTUACION_MAXIMA + ".");
        }
    }
}

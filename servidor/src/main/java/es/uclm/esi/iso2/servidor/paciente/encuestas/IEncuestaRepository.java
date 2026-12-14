package es.uclm.esi.iso2.servidor.paciente.encuestas;

import java.util.List;
import java.util.Optional;

/**
 * Registro de las respuestas a las encuestas de satisfacción del CU09 (D-57). Es de solo añadir y admite una
 * única respuesta por prueba.
 */
public interface IEncuestaRepository {

    /**
     * Guarda una respuesta.
     *
     * @throws IllegalStateException si la prueba ya tiene una respuesta
     */
    EncuestaSatisfaccion anadir(EncuestaSatisfaccion encuesta);

    /** Respuesta de una prueba, si la tiene. */
    Optional<EncuestaSatisfaccion> buscarPorPrueba(String idPrueba);

    /** Respuestas de un paciente, de la más reciente a la más antigua. */
    List<EncuestaSatisfaccion> buscarPorPaciente(String idPaciente);

    /** Todas las respuestas, en orden de registro (para quien quiera estudiar la satisfacción del servicio). */
    List<EncuestaSatisfaccion> obtenerTodas();
}

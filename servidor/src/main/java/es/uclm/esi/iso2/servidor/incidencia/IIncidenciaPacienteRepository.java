package es.uclm.esi.iso2.servidor.incidencia;

import java.util.List;
import java.util.Optional;

/**
 * Registro de las incidencias que comunican los pacientes (CU08, D-53). Lo escribe el paciente y lo lee y actualiza
 * Admisión. No se borra ninguna incidencia (D-12): cerrarla la sustituye por la misma con sus datos de cierre.
 */
public interface IIncidenciaPacienteRepository {

    /**
     * Guarda una incidencia nueva.
     *
     * @throws IllegalStateException si ya hay una con el mismo identificador
     */
    IncidenciaPaciente anadir(IncidenciaPaciente incidencia);

    /**
     * Sustituye una incidencia ya guardada por su nueva versión (al cerrarla).
     *
     * @throws IllegalArgumentException si no hay ninguna con ese identificador
     */
    IncidenciaPaciente actualizar(IncidenciaPaciente incidencia);

    /** Incidencia por su identificador; vacío si no existe o es null. */
    Optional<IncidenciaPaciente> buscarPorId(String idIncidencia);

    /** Incidencias de un paciente, de la más reciente a la más antigua. */
    List<IncidenciaPaciente> buscarPorPaciente(String idPaciente);

    /** Incidencias abiertas de todos los pacientes, de la más antigua a la más reciente (orden de atención). */
    List<IncidenciaPaciente> buscarAbiertas();

    /** Incidencias cerradas de todos los pacientes, de la cerrada más recientemente a la más antigua. */
    List<IncidenciaPaciente> buscarCerradas();

    /**
     * Reserva el identificador de envío de un formulario, como en el CU21 (D-35): la primera vez lo guarda y devuelve
     * true; si ya se había usado (el formulario se envió dos veces) devuelve false.
     *
     * @return true si es la primera vez que se usa; false si ya se usó o es null o vacío
     */
    boolean reservarClaveEnvio(String claveEnvio);

    /** Libera un identificador de envío reservado si no se llegó a guardar la incidencia. */
    void liberarClaveEnvio(String claveEnvio);
}

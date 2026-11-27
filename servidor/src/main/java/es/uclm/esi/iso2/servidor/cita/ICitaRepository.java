package es.uclm.esi.iso2.servidor.cita;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Contrato de persistencia para el repositorio de citas.
 * Diseñado bajo inversión de dependencias (DIP) y desacoplado de la tecnología de almacenamiento.
 */
public interface ICitaRepository {

    /**
     * Guarda o actualiza una cita en el repositorio.
     */
    Cita guardar(Cita cita);

    /**
     * Busca una cita por su identificador único.
     */
    Optional<Cita> buscarPorId(String idCita);

    /**
     * Obtiene todas las citas asociadas a un paciente (incluyendo realizadas para historial clínico).
     */
    List<Cita> buscarPorPaciente(String idPaciente);

    /**
     * Obtiene todas las citas asignadas a un doctor.
     */
    List<Cita> buscarPorDoctor(String idDoctor);

    /**
     * Obtiene todas las citas asignadas a una sala o equipo.
     */
    List<Cita> buscarPorSalaOEquipo(String idSalaOEquipo);

    /**
     * Comprueba si el doctor ya tiene otra cita activa (PROGRAMADA o REPROGRAMADA) en la misma fecha y hora.
     */
    boolean existeConflictoDoctor(String idDoctor, LocalDateTime fechaHora, String idCitaExcluir);

    /**
     * Comprueba si el paciente ya tiene otra cita activa (PROGRAMADA o REPROGRAMADA) en la misma fecha y hora.
     */
    boolean existeConflictoPaciente(String idPaciente, LocalDateTime fechaHora, String idCitaExcluir);

    /**
     * Comprueba si la sala o equipo ya está ocupada por otra cita activa en la misma fecha y hora.
     */
    boolean existeConflictoSala(String idSalaOEquipo, LocalDateTime fechaHora, String idCitaExcluir);

    /**
     * Retorna todas las citas registradas en el sistema.
     */
    List<Cita> obtenerTodas();

    /**
     * Limpia el repositorio (método de utilidad para pruebas).
     */
    void limpiar();

    default boolean existeConflictoDoctor(String idDoctor, LocalDateTime fechaHora, int duracionMinutos, String idCitaExcluir) {
        return existeConflictoDoctor(idDoctor, fechaHora, idCitaExcluir);
    }

    default boolean existeConflictoPaciente(String idPaciente, LocalDateTime fechaHora, int duracionMinutos, String idCitaExcluir) {
        return existeConflictoPaciente(idPaciente, fechaHora, idCitaExcluir);
    }

    default boolean existeConflictoSala(String idSalaOEquipo, LocalDateTime fechaHora, int duracionMinutos, String idCitaExcluir) {
        return existeConflictoSala(idSalaOEquipo, fechaHora, idCitaExcluir);
    }
}

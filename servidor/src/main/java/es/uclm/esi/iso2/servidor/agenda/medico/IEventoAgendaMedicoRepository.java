package es.uclm.esi.iso2.servidor.agenda.medico;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio de eventos de agenda de médicos (D-24).
 */
public interface IEventoAgendaMedicoRepository {

    /** Guarda o actualiza un evento. */
    void guardar(EventoAgendaMedico evento);

    /** Busca un evento por su identificador. */
    Optional<EventoAgendaMedico> buscarPorId(String id);

    /** Obtiene los eventos de un doctor para una fecha determinada, ordenados cronológicamente. */
    List<EventoAgendaMedico> buscarPorDoctorYFecha(String idDoctor, LocalDate fecha);

    /** Obtiene todos los eventos de un doctor. */
    List<EventoAgendaMedico> buscarPorDoctor(String idDoctor);

    /** Obtiene todos los eventos guardados. */
    List<EventoAgendaMedico> obtenerTodos();
}

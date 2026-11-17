package es.uclm.esi.iso2.servidor.agenda;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a las agendas de realización. Lo comparten el CU16 (el médico las gestiona) y los casos de
 * uso de admisión que citan en ellas (D-14).
 */
public interface IAgendaRepository {

    /** Guarda la agenda; si ya hay una con el mismo id, la sustituye. */
    void guardar(AgendaRealizacion agenda);

    Optional<AgendaRealizacion> buscarPorId(String idAgenda);

    /** Agendas que todavía no se han realizado, ordenadas por fecha y hora de inicio. */
    List<AgendaRealizacion> buscarNoRealizadas();

    List<AgendaRealizacion> obtenerTodas();
}

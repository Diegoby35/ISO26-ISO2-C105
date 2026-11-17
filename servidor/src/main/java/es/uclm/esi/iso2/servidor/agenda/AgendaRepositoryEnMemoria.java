package es.uclm.esi.iso2.servidor.agenda;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Repositorio de agendas en memoria. Como en el resto del proyecto (D-10, D-12), no se exige una
 * capa de persistencia, así que esta es la implementación que usa el sistema.
 */
public class AgendaRepositoryEnMemoria implements IAgendaRepository {

    private static final Comparator<AgendaRealizacion> POR_FECHA =
            Comparator.comparing(AgendaRealizacion::getFecha)
                    .thenComparing(AgendaRealizacion::getHoraInicio)
                    .thenComparing(AgendaRealizacion::getId);

    private final Map<String, AgendaRealizacion> agendas = new ConcurrentHashMap<>();

    @Override
    public void guardar(AgendaRealizacion agenda) {
        Objects.requireNonNull(agenda, "La agenda a guardar no puede ser nula");
        agendas.put(agenda.getId(), agenda);
    }

    @Override
    public Optional<AgendaRealizacion> buscarPorId(String idAgenda) {
        if (idAgenda == null || idAgenda.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(agendas.get(idAgenda.strip()));
    }

    @Override
    public List<AgendaRealizacion> buscarNoRealizadas() {
        return agendas.values().stream().filter(a -> !a.estaRealizada()).sorted(POR_FECHA).toList();
    }

    @Override
    public List<AgendaRealizacion> obtenerTodas() {
        return agendas.values().stream().sorted(POR_FECHA).toList();
    }
}

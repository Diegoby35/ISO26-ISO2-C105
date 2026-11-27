package es.uclm.esi.iso2.servidor.agenda.medico;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Implementación en memoria hilo-segura de {@link IEventoAgendaMedicoRepository}.
 */
public class EventoAgendaMedicoRepositoryEnMemoria implements IEventoAgendaMedicoRepository {

    private final Map<String, EventoAgendaMedico> eventos = new ConcurrentHashMap<>();

    @Override
    public void guardar(EventoAgendaMedico evento) {
        Objects.requireNonNull(evento, "El evento no puede ser nulo");
        eventos.put(evento.getId(), evento);
    }

    @Override
    public Optional<EventoAgendaMedico> buscarPorId(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(eventos.get(id.strip()));
    }

    @Override
    public List<EventoAgendaMedico> buscarPorDoctorYFecha(String idDoctor, LocalDate fecha) {
        if (idDoctor == null || idDoctor.isBlank() || fecha == null) {
            return List.of();
        }
        String docLimpio = idDoctor.strip();
        return eventos.values().stream()
                .filter(e -> e.getIdDoctor().equalsIgnoreCase(docLimpio) && e.getFecha().equals(fecha))
                .sorted(Comparator.comparing(EventoAgendaMedico::getHoraInicio))
                .toList();
    }

    @Override
    public List<EventoAgendaMedico> buscarPorDoctor(String idDoctor) {
        if (idDoctor == null || idDoctor.isBlank()) {
            return List.of();
        }
        String docLimpio = idDoctor.strip();
        return eventos.values().stream()
                .filter(e -> e.getIdDoctor().equalsIgnoreCase(docLimpio))
                .sorted(Comparator.comparing(EventoAgendaMedico::getFecha)
                        .thenComparing(EventoAgendaMedico::getHoraInicio))
                .toList();
    }

    @Override
    public List<EventoAgendaMedico> obtenerTodos() {
        return List.copyOf(eventos.values());
    }
}

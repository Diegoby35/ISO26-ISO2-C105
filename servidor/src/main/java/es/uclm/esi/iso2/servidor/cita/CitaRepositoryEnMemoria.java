package es.uclm.esi.iso2.servidor.cita;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Implementación simulada en memoria del repositorio de citas.
 * D-12: Proporciona persistencia en memoria concurrente sin requerir una base de datos externa.
 */
public class CitaRepositoryEnMemoria implements ICitaRepository {

    private final Map<String, Cita> citas = new ConcurrentHashMap<>();

    @Override
    public Cita guardar(Cita cita) {
        if (cita == null) {
            throw new IllegalArgumentException("La cita a guardar no puede ser nula");
        }
        citas.put(cita.getId(), cita);
        return cita;
    }

    @Override
    public Optional<Cita> buscarPorId(String idCita) {
        if (idCita == null || idCita.trim().isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(citas.get(idCita.trim()));
    }

    @Override
    public List<Cita> buscarPorPaciente(String idPaciente) {
        if (idPaciente == null || idPaciente.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return citas.values().stream()
                .filter(c -> idPaciente.trim().equalsIgnoreCase(c.getIdPaciente()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Cita> buscarPorDoctor(String idDoctor) {
        if (idDoctor == null || idDoctor.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return citas.values().stream()
                .filter(c -> idDoctor.trim().equalsIgnoreCase(c.getIdDoctor()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Cita> buscarPorSalaOEquipo(String idSalaOEquipo) {
        if (idSalaOEquipo == null || idSalaOEquipo.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return citas.values().stream()
                .filter(c -> idSalaOEquipo.trim().equalsIgnoreCase(c.getIdSalaOEquipo()))
                .collect(Collectors.toList());
    }

    @Override
    public boolean existeConflictoDoctor(String idDoctor, LocalDateTime fechaHora, String idCitaExcluir) {
        if (idDoctor == null || fechaHora == null) {
            return false;
        }
        return citas.values().stream()
                .filter(c -> !c.getId().equals(idCitaExcluir))
                .filter(c -> c.getEstado() == EstadoCita.PROGRAMADA || c.getEstado() == EstadoCita.REPROGRAMADA)
                .filter(c -> idDoctor.equalsIgnoreCase(c.getIdDoctor()))
                .anyMatch(c -> c.getFechaHora().isEqual(fechaHora));
    }

    @Override
    public boolean existeConflictoPaciente(String idPaciente, LocalDateTime fechaHora, String idCitaExcluir) {
        if (idPaciente == null || fechaHora == null) {
            return false;
        }
        return citas.values().stream()
                .filter(c -> !c.getId().equals(idCitaExcluir))
                .filter(c -> c.getEstado() == EstadoCita.PROGRAMADA || c.getEstado() == EstadoCita.REPROGRAMADA)
                .filter(c -> idPaciente.equalsIgnoreCase(c.getIdPaciente()))
                .anyMatch(c -> c.getFechaHora().isEqual(fechaHora));
    }

    @Override
    public boolean existeConflictoSala(String idSalaOEquipo, LocalDateTime fechaHora, String idCitaExcluir) {
        if (idSalaOEquipo == null || fechaHora == null) {
            return false;
        }
        return citas.values().stream()
                .filter(c -> !c.getId().equals(idCitaExcluir))
                .filter(c -> c.getEstado() == EstadoCita.PROGRAMADA || c.getEstado() == EstadoCita.REPROGRAMADA)
                .filter(c -> idSalaOEquipo.equalsIgnoreCase(c.getIdSalaOEquipo()))
                .anyMatch(c -> c.getFechaHora().isEqual(fechaHora));
    }

    @Override
    public List<Cita> obtenerTodas() {
        return new ArrayList<>(citas.values());
    }

    @Override
    public void limpiar() {
        citas.clear();
    }
}

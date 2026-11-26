package es.uclm.esi.iso2.servidor.cita;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.IParametrosCitacion;
import java.util.Objects;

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

    private final IParametrosCitacion parametrosCitacion;

    public CitaRepositoryEnMemoria() {
        this(HorarioCitacion::sinRestricciones);
    }

    public CitaRepositoryEnMemoria(IParametrosCitacion parametrosCitacion) {
        this.parametrosCitacion = Objects.requireNonNull(parametrosCitacion, "Los parámetros de citación no pueden ser nulos");
    }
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
        return existeConflictoDoctor(idDoctor, fechaHora, parametrosCitacion.duracionCitaMinutos(), idCitaExcluir);
    }

    @Override
    public boolean existeConflictoDoctor(String idDoctor, LocalDateTime fechaHora, int duracionMinutos, String idCitaExcluir) {
        if (idDoctor == null || idDoctor.isBlank() || fechaHora == null) {
            return false;
        }
        String doctorNormalizado = idDoctor.trim();
        return citas.values().stream()
                .filter(c -> !c.getId().equals(idCitaExcluir))
                .filter(c -> c.getEstado() == EstadoCita.PROGRAMADA || c.getEstado() == EstadoCita.REPROGRAMADA)
                .filter(c -> doctorNormalizado.equalsIgnoreCase(c.getIdDoctor()))
                .anyMatch(c -> solapan(c.getFechaHora(), fechaHora, duracionMinutos));
    }

    @Override
    public boolean existeConflictoPaciente(String idPaciente, LocalDateTime fechaHora, String idCitaExcluir) {
        return existeConflictoPaciente(idPaciente, fechaHora, parametrosCitacion.duracionCitaMinutos(), idCitaExcluir);
    }

    @Override
    public boolean existeConflictoPaciente(String idPaciente, LocalDateTime fechaHora, int duracionMinutos, String idCitaExcluir) {
        if (idPaciente == null || idPaciente.isBlank() || fechaHora == null) {
            return false;
        }
        String pacienteNormalizado = idPaciente.trim();
        return citas.values().stream()
                .filter(c -> !c.getId().equals(idCitaExcluir))
                .filter(c -> c.getEstado() == EstadoCita.PROGRAMADA || c.getEstado() == EstadoCita.REPROGRAMADA)
                .filter(c -> pacienteNormalizado.equalsIgnoreCase(c.getIdPaciente()))
                .anyMatch(c -> solapan(c.getFechaHora(), fechaHora, duracionMinutos));
    }

    @Override
    public boolean existeConflictoSala(String idSalaOEquipo, LocalDateTime fechaHora, String idCitaExcluir) {
        return existeConflictoSala(idSalaOEquipo, fechaHora, parametrosCitacion.duracionCitaMinutos(), idCitaExcluir);
    }

    @Override
    public boolean existeConflictoSala(String idSalaOEquipo, LocalDateTime fechaHora, int duracionMinutos, String idCitaExcluir) {
        if (idSalaOEquipo == null || idSalaOEquipo.isBlank() || fechaHora == null) {
            return false;
        }
        String salaNormalizada = idSalaOEquipo.trim();
        return citas.values().stream()
                .filter(c -> !c.getId().equals(idCitaExcluir))
                .filter(c -> c.getEstado() == EstadoCita.PROGRAMADA || c.getEstado() == EstadoCita.REPROGRAMADA)
                .filter(c -> salaNormalizada.equalsIgnoreCase(c.getIdSalaOEquipo()))
                .anyMatch(c -> solapan(c.getFechaHora(), fechaHora, duracionMinutos));
    }

    private boolean solapan(LocalDateTime inicioExistente, LocalDateTime inicioNueva, int duracionMinutos) {
        int duracion = duracionMinutos > 0 ? duracionMinutos : parametrosCitacion.duracionCitaMinutos();
        LocalDateTime finExistente = inicioExistente.plusMinutes(duracion);
        LocalDateTime finNueva = inicioNueva.plusMinutes(duracion);
        return inicioExistente.isBefore(finNueva) && finExistente.isAfter(inicioNueva);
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

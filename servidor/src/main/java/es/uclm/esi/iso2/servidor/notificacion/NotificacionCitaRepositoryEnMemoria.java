package es.uclm.esi.iso2.servidor.notificacion;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Implementación en memoria del repositorio de notificaciones de citas. */
public class NotificacionCitaRepositoryEnMemoria implements INotificacionCitaRepository {

    private final ConcurrentMap<String, NotificacionCita> almacenamiento = new ConcurrentHashMap<>();

    @Override
    public void guardar(NotificacionCita notificacion) {
        almacenamiento.put(notificacion.idNotificacion(), notificacion);
    }

    @Override
    public boolean guardarSiNueva(NotificacionCita notificacion) {
        return almacenamiento.putIfAbsent(notificacion.idNotificacion(), notificacion) == null;
    }

    @Override
    public Optional<NotificacionCita> buscarPorId(String idNotificacion) {
        if (idNotificacion == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(almacenamiento.get(idNotificacion));
    }

    @Override
    public List<NotificacionCita> buscarPorPaciente(String idPaciente) {
        if (idPaciente == null) {
            return List.of();
        }
        return almacenamiento.values().stream()
                .filter(n -> n.idPaciente().equals(idPaciente))
                .sorted(Comparator.comparing(NotificacionCita::fechaHoraCita))
                .toList();
    }

    @Override
    public List<NotificacionCita> buscarPorCita(String idCita) {
        if (idCita == null) {
            return List.of();
        }
        return almacenamiento.values().stream()
                .filter(n -> n.idCita().equals(idCita))
                .sorted(Comparator.comparing(NotificacionCita::fechaProgramadaEnvio))
                .toList();
    }

    @Override
    public List<NotificacionCita> buscarProgramadas() {
        return almacenamiento.values().stream()
                .filter(n -> n.estado() == EstadoNotificacion.PROGRAMADA)
                .sorted(Comparator.comparing(NotificacionCita::fechaProgramadaEnvio))
                .toList();
    }

    @Override
    public List<NotificacionCita> obtenerTodas() {
        return almacenamiento.values().stream()
                .sorted(Comparator.comparing(NotificacionCita::fechaProgramadaEnvio))
                .toList();
    }
}
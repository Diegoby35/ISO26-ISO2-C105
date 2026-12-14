package es.uclm.esi.iso2.servidor.solicitud;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Repositorio de solicitudes en memoria. El proyecto no requiere una capa de persistencia
 * (D-10), así que esta es la implementación definitiva, no una provisional.
 */
public class SolicitudRepositoryEnMemoria implements ISolicitudRepository {

    private final Map<String, SolicitudPruebaDiagnostica> solicitudes = new ConcurrentHashMap<>();

    @Override
    public void guardar(SolicitudPruebaDiagnostica solicitud) {
        solicitudes.put(solicitud.idSolicitud(), solicitud);
    }

    @Override
    public Optional<SolicitudPruebaDiagnostica> buscarPorId(String idSolicitud) {
        return Optional.ofNullable(idSolicitud).map(solicitudes::get);
    }

    @Override
    public List<SolicitudPruebaDiagnostica> buscarPendientes() {
        return filtrar(s -> s.estado() == EstadoSolicitud.PENDIENTE);
    }

    @Override
    public List<SolicitudPruebaDiagnostica> buscarPorPaciente(String idPaciente) {
        return filtrar(s -> s.idPaciente().equals(idPaciente));
    }

    @Override
    public List<SolicitudPruebaDiagnostica> buscarPorMedico(String idMedicoPrescriptor) {
        return filtrar(s -> s.idMedicoPrescriptor().equals(idMedicoPrescriptor));
    }

    @Override
    public List<SolicitudPruebaDiagnostica> obtenerTodas() {
        return List.copyOf(solicitudes.values());
    }

    private List<SolicitudPruebaDiagnostica> filtrar(Predicate<SolicitudPruebaDiagnostica> criterio) {
        return solicitudes.values().stream().filter(criterio).toList();
    }
}

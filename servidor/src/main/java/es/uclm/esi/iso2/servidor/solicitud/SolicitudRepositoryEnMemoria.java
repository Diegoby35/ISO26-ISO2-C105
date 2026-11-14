package es.uclm.esi.iso2.servidor.solicitud;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Implementación en memoria del repositorio, hasta que se decida la persistencia. */
public class SolicitudRepositoryEnMemoria implements ISolicitudRepository {

    private final Map<String, SolicitudPruebaDiagnostica> solicitudes = new ConcurrentHashMap<>();

    @Override
    public void guardar(SolicitudPruebaDiagnostica solicitud) {
        solicitudes.put(solicitud.idSolicitud(), solicitud);
    }

    @Override
    public Optional<SolicitudPruebaDiagnostica> buscarPorId(String idSolicitud) {
        return Optional.ofNullable(solicitudes.get(idSolicitud));
    }

    @Override
    public List<SolicitudPruebaDiagnostica> buscarPendientes() {
        return solicitudes.values().stream()
                .filter(s -> s.estado() == EstadoSolicitud.PENDIENTE)
                .toList();
    }
}

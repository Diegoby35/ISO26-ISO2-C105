package es.uclm.esi.iso2.servidor.solicitud;

import java.util.List;
import java.util.Optional;

/** Persistencia de solicitudes; la usan después citación (admisión) y seguimiento. */
public interface ISolicitudRepository {
    void guardar(SolicitudPruebaDiagnostica solicitud);

    Optional<SolicitudPruebaDiagnostica> buscarPorId(String idSolicitud);

    List<SolicitudPruebaDiagnostica> buscarPendientes();
}

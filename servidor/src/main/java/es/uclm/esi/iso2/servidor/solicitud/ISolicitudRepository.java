package es.uclm.esi.iso2.servidor.solicitud;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a las solicitudes de prueba. Lo comparten los casos de uso que trabajan con ellas
 * (el CU11 las crea, el CU15 las consulta y la citación las cambia de estado). D-10.
 */
public interface ISolicitudRepository {

    /** Guarda la solicitud; si ya hay una con el mismo id, la sustituye. */
    void guardar(SolicitudPruebaDiagnostica solicitud);

    Optional<SolicitudPruebaDiagnostica> buscarPorId(String idSolicitud);

    List<SolicitudPruebaDiagnostica> buscarPendientes();

    List<SolicitudPruebaDiagnostica> buscarPorPaciente(String idPaciente);

    List<SolicitudPruebaDiagnostica> buscarPorMedico(String idMedicoPrescriptor);

    /** Todas las solicitudes registradas, para consultas globales agregadas. */
    List<SolicitudPruebaDiagnostica> obtenerTodas();
}

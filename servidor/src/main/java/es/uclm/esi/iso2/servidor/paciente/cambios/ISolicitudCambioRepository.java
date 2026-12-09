package es.uclm.esi.iso2.servidor.paciente.cambios;

import java.util.List;
import java.util.Optional;

/**
 * Registro de las solicitudes de cambio de cita del CU03 (D-48). Lo escribe el paciente y lo leerá Admisión para
 * gestionarlas ({@link #buscarPendientes()}).
 */
public interface ISolicitudCambioRepository {

    /** Guarda una solicitud nueva. */
    SolicitudCambioCita anadir(SolicitudCambioCita solicitud);

    /** Solicitud pendiente de una cita, si la tiene (solo puede haber una). */
    Optional<SolicitudCambioCita> buscarPendientePorCita(String idCita);

    /** Solicitudes de un paciente, de la más reciente a la más antigua. */
    List<SolicitudCambioCita> buscarPorPaciente(String idPaciente);

    /** Solicitudes pendientes de todos los pacientes, de la más antigua a la más reciente (orden de atención). */
    List<SolicitudCambioCita> buscarPendientes();
}

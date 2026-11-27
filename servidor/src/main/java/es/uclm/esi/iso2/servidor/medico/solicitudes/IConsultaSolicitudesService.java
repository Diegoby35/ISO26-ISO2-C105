package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/** Contrato de consulta de solicitudes de pruebas del médico (CU15). */
public interface IConsultaSolicitudesService {

    /**
     * Consulta las solicitudes prescritas por el médico, aplicando los filtros opcionales.
     *
     * @throws SecurityException si el usuario no es un médico autorizado
     */
    List<SolicitudPruebaDiagnostica> consultarSolicitudes(
            String idMedico, String filtroPaciente, LocalDate fechaInicio, LocalDate fechaFin, EstadoSolicitud estado);
}

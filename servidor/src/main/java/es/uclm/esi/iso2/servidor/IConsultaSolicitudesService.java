package es.uclm.esi.iso2.servidor;

import java.time.LocalDate;
import java.util.List;

public interface IConsultaSolicitudesService {
    List<SolicitudPrueba> consultarSolicitudes(
            String idMedico,
            boolean autorizado,
            String filtroPaciente,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            EstadoSolicitud estado);
}
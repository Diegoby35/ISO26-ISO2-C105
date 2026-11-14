package es.uclm.esi.iso2.servidor.cu15;

import java.time.LocalDate;
import java.util.List;

public interface IConsultaSolicitudesService {
    List<SolicitudPrueba> consultarSolicitudes(
            String idMedicoSolicitante,
            boolean medicoAutorizado,
            String filtroPaciente,
            String filtroPrueba,
            LocalDate filtroFecha,
            EstadoSolicitud filtroEstado
    );
}

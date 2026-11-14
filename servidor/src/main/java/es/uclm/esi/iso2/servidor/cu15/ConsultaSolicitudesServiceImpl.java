package es.uclm.esi.iso2.servidor.cu15;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class ConsultaSolicitudesServiceImpl implements IConsultaSolicitudesService {

    private final List<SolicitudPrueba> repositorioSolicitudes;

    public ConsultaSolicitudesServiceImpl(List<SolicitudPrueba> solicitudesIniciales) {
        this.repositorioSolicitudes = solicitudesIniciales != null
                ? Collections.unmodifiableList(new ArrayList<>(solicitudesIniciales))
                : Collections.emptyList();
    }

    @Override
    public List<SolicitudPrueba> consultarSolicitudes(
            String idMedicoSolicitante,
            boolean medicoAutorizado,
            String filtroPaciente,
            String filtroPrueba,
            LocalDate filtroFecha,
            EstadoSolicitud filtroEstado) {

        if (!medicoAutorizado || idMedicoSolicitante == null || idMedicoSolicitante.isBlank()) {
            throw new SecurityException("Médico no autorizado para consultar solicitudes.");
        }

        return repositorioSolicitudes.stream()
                .filter(s -> s.getIdMedico().equals(idMedicoSolicitante))
                .filter(s -> filtroPaciente == null || filtroPaciente.isBlank()
                        || s.getIdPaciente().equalsIgnoreCase(filtroPaciente)
                        || s.getNombrePaciente().toLowerCase().contains(filtroPaciente.toLowerCase()))
                .filter(s -> filtroPrueba == null || filtroPrueba.isBlank()
                        || s.getTipoPrueba().toLowerCase().contains(filtroPrueba.toLowerCase()))
                .filter(s -> filtroFecha == null || s.getFechaSolicitud().equals(filtroFecha))
                .filter(s -> filtroEstado == null || s.getEstado() == filtroEstado)
                .collect(Collectors.toUnmodifiableList());
    }
}

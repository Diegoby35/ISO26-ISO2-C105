package es.uclm.esi.iso2.servidor;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class ConsultaSolicitudesServiceImpl implements IConsultaSolicitudesService {

    private final List<SolicitudPrueba> repositorioSolicitudes;

    public ConsultaSolicitudesServiceImpl(List<SolicitudPrueba> repositorioSolicitudes) {
        this.repositorioSolicitudes = repositorioSolicitudes != null
                ? List.copyOf(repositorioSolicitudes)
                : Collections.emptyList();
    }

    @Override
    public List<SolicitudPrueba> consultarSolicitudes(
            String idMedico,
            boolean autorizado,
            String filtroPaciente,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            EstadoSolicitud estado) {
        if (!autorizado || idMedico == null || idMedico.isBlank()) {
            throw new SecurityException("Medico no autorizado para consultar solicitudes.");
        }

        List<SolicitudPrueba> resultado = repositorioSolicitudes.stream()
                .filter(s -> s.getIdMedico().equals(idMedico))
                .filter(s -> filtroPaciente == null || filtroPaciente.isBlank()
                        || s.getIdPaciente().equalsIgnoreCase(filtroPaciente)
                        || s.getNombrePaciente().toLowerCase().contains(filtroPaciente.toLowerCase()))
                .filter(s -> fechaInicio == null || !s.getFechaSolicitud().isBefore(fechaInicio))
                .filter(s -> fechaFin == null || !s.getFechaSolicitud().isAfter(fechaFin))
                .filter(s -> estado == null || s.getEstado() == estado)
                .collect(Collectors.toList());

        return Collections.unmodifiableList(resultado);
    }
}
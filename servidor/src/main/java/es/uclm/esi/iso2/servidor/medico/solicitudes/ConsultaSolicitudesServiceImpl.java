package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/** Lógica de solo lectura del CU15: autorización y filtros sobre el repositorio compartido de solicitudes. */
public class ConsultaSolicitudesServiceImpl implements IConsultaSolicitudesService {

    private static final Comparator<SolicitudPruebaDiagnostica> MAS_RECIENTE_PRIMERO =
            Comparator.comparing(SolicitudPruebaDiagnostica::fechaSolicitud).reversed()
                    .thenComparing(SolicitudPruebaDiagnostica::idSolicitud);

    private final IControlAccesoMedico controlAcceso;
    private final ISolicitudRepository repositorio;

    public ConsultaSolicitudesServiceImpl(IControlAccesoMedico controlAcceso, ISolicitudRepository repositorio) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.repositorio = Objects.requireNonNull(repositorio);
    }

    @Override
    public List<SolicitudPruebaDiagnostica> consultarSolicitudes(
            String idMedico, String filtroPaciente, LocalDate fechaInicio, LocalDate fechaFin, EstadoSolicitud estado) {
        if (idMedico == null || idMedico.isBlank() || !controlAcceso.esMedicoAutorizado(idMedico)) {
            throw new SecurityException("Solo un médico autorizado puede consultar solicitudes.");
        }

        String paciente = filtroPaciente == null || filtroPaciente.isBlank() ? null : filtroPaciente.strip();
        return repositorio.buscarPorMedico(idMedico).stream()
                .filter(s -> paciente == null || s.idPaciente().equalsIgnoreCase(paciente))
                .filter(s -> fechaInicio == null || !s.fechaSolicitud().toLocalDate().isBefore(fechaInicio))
                .filter(s -> fechaFin == null || !s.fechaSolicitud().toLocalDate().isAfter(fechaFin))
                .filter(s -> estado == null || s.estado() == estado)
                .sorted(MAS_RECIENTE_PRIMERO)
                .toList();
    }
}

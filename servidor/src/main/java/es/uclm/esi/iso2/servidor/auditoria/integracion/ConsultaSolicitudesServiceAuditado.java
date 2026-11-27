package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IConsultaSolicitudesService;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/** Decorador del CU15 que audita cada solicitud clínica mostrada, conforme a D-22. */
public class ConsultaSolicitudesServiceAuditado implements IConsultaSolicitudesService {

    static final String CASO_DE_USO = "CU15";

    private final IConsultaSolicitudesService servicio;
    private final IAuditoriaClinica auditoria;

    public ConsultaSolicitudesServiceAuditado(IConsultaSolicitudesService servicio, IAuditoriaClinica auditoria) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
    }

    @Override
    public List<SolicitudPruebaDiagnostica> consultarSolicitudes(
            String idMedico, String filtroPaciente, LocalDate fechaInicio, LocalDate fechaFin, EstadoSolicitud estado) {
        List<SolicitudPruebaDiagnostica> resultado;
        try {
            resultado = servicio.consultarSolicitudes(idMedico, filtroPaciente, fechaInicio, fechaFin, estado);
        } catch (SecurityException e) {
            registrar(idMedico, null, null, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (SolicitudPruebaDiagnostica solicitud : resultado) {
            registrar(idMedico, solicitud.idPaciente(), solicitud.idSolicitud(), ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    private void registrar(String idMedico, String idPaciente, String idSolicitud, ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idMedico, idPaciente, TipoRecursoClinico.SOLICITUD_PRUEBA, idSolicitud,
                OperacionClinica.CONSULTAR, resultado);
    }
}

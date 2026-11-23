package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.DatosModificacionSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IGestionSolicitudesService;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoGestionSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/**
 * Decorador del CU14 que audita cada consulta, modificación y eliminación de solicitudes (CU35, D-20).
 * Implementa el mismo contrato y delega en el servicio real, así que el CU14 no cambia.
 *
 * <p>Si una operación se rechaza por permisos, se registra como DENEGADA. Para que la traza diga de qué
 * paciente era la solicitud, se consulta (solo lectura) el repositorio compartido de solicitudes. Eliminar
 * una solicitud es un borrado lógico, así que se audita como MODIFICAR.
 */
public class GestionSolicitudesServiceAuditado implements IGestionSolicitudesService {

    static final String CASO_DE_USO = "CU14";

    private final IGestionSolicitudesService servicio;
    private final IAuditoriaClinica auditoria;
    private final ISolicitudRepository solicitudes;

    public GestionSolicitudesServiceAuditado(IGestionSolicitudesService servicio, IAuditoriaClinica auditoria,
                                             ISolicitudRepository solicitudes) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.solicitudes = Objects.requireNonNull(solicitudes);
    }

    @Override
    public List<ResultadoGestionSolicitud> consultarSolicitudes(String idMedico) {
        List<ResultadoGestionSolicitud> resultado;
        try {
            resultado = servicio.consultarSolicitudes(idMedico);
        } catch (SecurityException e) {
            registrar(idMedico, null, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        // Una traza por solicitud mostrada: cada una puede ser de un paciente distinto
        for (ResultadoGestionSolicitud solicitud : resultado) {
            registrar(idMedico, solicitud.idPaciente(), solicitud.idSolicitud(), OperacionClinica.CONSULTAR,
                    ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public ResultadoGestionSolicitud consultarSolicitud(String idMedico, String idSolicitud) {
        return auditar(idMedico, idSolicitud, OperacionClinica.CONSULTAR,
                () -> servicio.consultarSolicitud(idMedico, idSolicitud));
    }

    @Override
    public ResultadoGestionSolicitud modificarSolicitud(String idMedico, DatosModificacionSolicitud datos) {
        String idSolicitud = datos == null ? null : datos.idSolicitud();
        return auditar(idMedico, idSolicitud, OperacionClinica.MODIFICAR,
                () -> servicio.modificarSolicitud(idMedico, datos));
    }

    @Override
    public ResultadoGestionSolicitud eliminarSolicitud(String idMedico, String idSolicitud) {
        return auditar(idMedico, idSolicitud, OperacionClinica.MODIFICAR,
                () -> servicio.eliminarSolicitud(idMedico, idSolicitud));
    }

    /** El catálogo no son datos de pacientes: no se audita. */
    @Override
    public List<TipoPrueba> consultarCatalogo() {
        return servicio.consultarCatalogo();
    }

    private ResultadoGestionSolicitud auditar(String idMedico, String idSolicitud, OperacionClinica operacion,
                                              Supplier<ResultadoGestionSolicitud> llamada) {
        try {
            ResultadoGestionSolicitud resultado = llamada.get();
            registrar(idMedico, resultado.idPaciente(), resultado.idSolicitud(), operacion, ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            registrar(idMedico, pacienteDe(idSolicitud), idSolicitud, operacion, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private String pacienteDe(String idSolicitud) {
        if (idSolicitud == null || idSolicitud.isBlank()) {
            return null;
        }
        return solicitudes.buscarPorId(idSolicitud.strip()).map(SolicitudPruebaDiagnostica::idPaciente).orElse(null);
    }

    private void registrar(String idMedico, String idPaciente, String idSolicitud, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idMedico, idPaciente, TipoRecursoClinico.SOLICITUD_PRUEBA, idSolicitud,
                operacion, resultado);
    }
}

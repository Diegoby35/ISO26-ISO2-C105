package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.IPlanSeguimientoService;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.ResultadoPlanSeguimiento;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.ResultadoSeguimiento;

/**
 * Decorador del CU10 que audita las consultas del paciente a su plan de seguimiento (CU35, D-22, D-44).
 *
 * <p>Que el paciente lea sus propios datos clínicos también es un acceso: cada prueba de seguimiento mostrada deja
 * un CONSULTAR de la PRESCRIPCION_SEGUIMIENTO, y una consulta rechazada por permisos queda como DENEGADO con el
 * paciente pedido.</p>
 */
public class PlanSeguimientoServiceAuditado implements IPlanSeguimientoService {

    static final String CASO_DE_USO = "CU10";

    private final IPlanSeguimientoService servicio;
    private final IAuditoriaClinica auditoria;

    public PlanSeguimientoServiceAuditado(IPlanSeguimientoService servicio, IAuditoriaClinica auditoria) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
    }

    @Override
    public ResultadoPlanSeguimiento consultarPlan(String idPaciente) {
        ResultadoPlanSeguimiento plan;
        try {
            plan = servicio.consultarPlan(idPaciente);
        } catch (SecurityException e) {
            auditoria.registrar(CASO_DE_USO, idPaciente, idPaciente, TipoRecursoClinico.PRESCRIPCION_SEGUIMIENTO,
                    null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (ResultadoSeguimiento seguimiento : plan.seguimientos()) {
            auditoria.registrar(CASO_DE_USO, idPaciente, plan.idPaciente(), TipoRecursoClinico.PRESCRIPCION_SEGUIMIENTO,
                    seguimiento.idPrescripcion(), OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        return plan;
    }
}

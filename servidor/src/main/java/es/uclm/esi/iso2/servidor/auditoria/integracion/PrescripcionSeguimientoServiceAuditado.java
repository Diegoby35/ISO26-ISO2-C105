package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.seguimiento.DatosPrescripcion;
import es.uclm.esi.iso2.servidor.medico.seguimiento.IPrescripcionSeguimientoService;
import es.uclm.esi.iso2.servidor.medico.seguimiento.ResultadoPrescripcion;

/**
 * Decorador del CU12 que audita las prescripciones de seguimiento (CU35, D-22, D-28). Implementa el mismo
 * contrato y delega en el servicio real, así que el CU12 no cambia.
 *
 * <p>Prescribir es CREAR y consultar deja un CONSULTAR por cada prescripción mostrada. Lo rechazado por
 * permisos queda DENEGADO, con el paciente que se pidió. Los errores de datos no se registran.
 */
public class PrescripcionSeguimientoServiceAuditado implements IPrescripcionSeguimientoService {

    static final String CASO_DE_USO = "CU12";

    private final IPrescripcionSeguimientoService servicio;
    private final IAuditoriaClinica auditoria;

    public PrescripcionSeguimientoServiceAuditado(IPrescripcionSeguimientoService servicio,
                                                  IAuditoriaClinica auditoria) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
    }

    @Override
    public ResultadoPrescripcion prescribir(String idMedico, DatosPrescripcion datos) {
        String idPaciente = datos == null ? null : datos.idPaciente();
        try {
            ResultadoPrescripcion resultado = servicio.prescribir(idMedico, datos);
            registrar(idMedico, idPaciente, resultado.idPrescripcion(), OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            registrar(idMedico, idPaciente, null, OperacionClinica.CREAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    @Override
    public List<ResultadoPrescripcion> consultarPorPaciente(String idMedico, String idPaciente) {
        try {
            List<ResultadoPrescripcion> resultado = servicio.consultarPorPaciente(idMedico, idPaciente);
            resultado.forEach(p -> registrar(idMedico, p.idPaciente(), p.idPrescripcion(),
                    OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO));
            return resultado;
        } catch (SecurityException e) {
            registrar(idMedico, idPaciente, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    /** El catálogo no son datos de pacientes: no se audita. */
    @Override
    public List<TipoPrueba> consultarCatalogo() {
        return servicio.consultarCatalogo();
    }

    private void registrar(String idMedico, String idPaciente, String idPrescripcion, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idMedico, idPaciente, TipoRecursoClinico.PRESCRIPCION_SEGUIMIENTO,
                idPrescripcion, operacion, resultado);
    }
}

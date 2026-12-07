package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.servidor.administracion.bajas.DatosBaja;
import es.uclm.esi.iso2.servidor.administracion.bajas.IBajaPacientesService;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoBajaPaciente;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoPacientesActivos;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResumenPaciente;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;

/**
 * Decorador del CU24 que audita quién consulta la ficha de un paciente para darlo de baja y quién lo da de baja
 * (CU35, D-22, D-37). Implementa el mismo contrato y delega en el servicio real. La baja se audita como
 * MODIFICAR, porque la ficha no desaparece (D-12).
 *
 * <p>El listado deja una traza por paciente mostrado. Lo que se rechaza por permisos queda como DENEGADO, sin
 * leer ninguna ficha; los errores de datos o de estado no se registran. La traza no copia datos del paciente ni
 * el motivo de la baja.
 */
public class BajaPacientesServiceAuditado implements IBajaPacientesService {

    static final String CASO_DE_USO = "CU24";

    private final IBajaPacientesService servicio;
    private final IAuditoriaClinica auditoria;

    public BajaPacientesServiceAuditado(IBajaPacientesService servicio, IAuditoriaClinica auditoria) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
    }

    @Override
    public ResultadoPacientesActivos consultarPacientesActivos(String idAdministrativo, String filtro) {
        ResultadoPacientesActivos resultado;
        try {
            resultado = servicio.consultarPacientesActivos(idAdministrativo, filtro);
        } catch (SecurityException e) {
            registrar(idAdministrativo, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (ResumenPaciente paciente : resultado.pacientes()) {
            registrar(idAdministrativo, paciente.idPaciente(), OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public ResultadoBajaPaciente consultarPaciente(String idAdministrativo, String idPaciente) {
        return auditar(idAdministrativo, idPaciente, OperacionClinica.CONSULTAR,
                () -> servicio.consultarPaciente(idAdministrativo, idPaciente));
    }

    @Override
    public ResultadoBajaPaciente darDeBaja(String idAdministrativo, DatosBaja datos) {
        return auditar(idAdministrativo, datos == null ? null : datos.idPaciente(), OperacionClinica.MODIFICAR,
                () -> servicio.darDeBaja(idAdministrativo, datos));
    }

    private ResultadoBajaPaciente auditar(String idUsuario, String idPaciente, OperacionClinica operacion,
                                          Supplier<ResultadoBajaPaciente> llamada) {
        try {
            ResultadoBajaPaciente resultado = llamada.get();
            registrar(idUsuario, resultado.paciente().idPaciente(), operacion, ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            registrar(idUsuario, idPaciente, operacion, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private void registrar(String idUsuario, String idPaciente, OperacionClinica operacion, ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, TipoRecursoClinico.FICHA_PACIENTE, idPaciente,
                operacion, resultado);
    }
}

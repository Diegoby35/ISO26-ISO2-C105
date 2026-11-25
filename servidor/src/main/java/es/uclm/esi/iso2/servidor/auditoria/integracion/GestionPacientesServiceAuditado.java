package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.servidor.administracion.pacientes.DatosPaciente;
import es.uclm.esi.iso2.servidor.administracion.pacientes.IGestionPacientesService;
import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoListadoPacientes;
import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoPaciente;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Decorador del CU23 que audita quién consulta, crea o modifica la ficha de un paciente (CU35, D-21, D-22).
 * Implementa el mismo contrato y delega en el servicio real. El identificador del dato es el del paciente.
 *
 * <p>El listado deja una traza por ficha mostrada. Lo que se rechaza por permisos queda como DENEGADO, sin leer
 * ninguna ficha; los errores de datos o de estado no se registran. La traza no copia los datos de la ficha.
 */
public class GestionPacientesServiceAuditado implements IGestionPacientesService {

    static final String CASO_DE_USO = "CU23";

    private final IGestionPacientesService servicio;
    private final IAuditoriaClinica auditoria;

    public GestionPacientesServiceAuditado(IGestionPacientesService servicio, IAuditoriaClinica auditoria) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
    }

    @Override
    public ResultadoListadoPacientes consultarPacientes(String idAdministrativo, String filtro) {
        ResultadoListadoPacientes resultado;
        try {
            resultado = servicio.consultarPacientes(idAdministrativo, filtro);
        } catch (SecurityException e) {
            registrar(idAdministrativo, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (FichaPaciente ficha : resultado.pacientes()) {
            registrar(idAdministrativo, ficha.idPaciente(), OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public ResultadoPaciente consultarPaciente(String idAdministrativo, String idPaciente) {
        return auditar(idAdministrativo, idPaciente, OperacionClinica.CONSULTAR,
                () -> servicio.consultarPaciente(idAdministrativo, idPaciente));
    }

    @Override
    public ResultadoPaciente darDeAlta(String idAdministrativo, DatosPaciente datos) {
        return auditar(idAdministrativo, null, OperacionClinica.CREAR,
                () -> servicio.darDeAlta(idAdministrativo, datos));
    }

    @Override
    public ResultadoPaciente modificar(String idAdministrativo, String idPaciente, DatosPaciente datos) {
        return auditar(idAdministrativo, idPaciente, OperacionClinica.MODIFICAR,
                () -> servicio.modificar(idAdministrativo, idPaciente, datos));
    }

    private ResultadoPaciente auditar(String idUsuario, String idPaciente, OperacionClinica operacion,
                                      Supplier<ResultadoPaciente> llamada) {
        try {
            ResultadoPaciente resultado = llamada.get();
            registrar(idUsuario, resultado.ficha().idPaciente(), operacion, ResultadoAcceso.PERMITIDO);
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

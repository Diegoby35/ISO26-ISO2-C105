package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.seguimiento.IGeneracionCitasSeguimientoService;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoGeneracionSeguimiento;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoNecesidadCita;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoNecesidadesCita;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;

/**
 * Decorador del CU13 que audita la generación de necesidades de cita y su consulta (CU35, D-22, D-34).
 * La generación del temporizador se registra con el usuario {@link #USUARIO_SISTEMA}.
 */
public class GeneracionCitasSeguimientoServiceAuditado implements IGeneracionCitasSeguimientoService {

    static final String CASO_DE_USO = "CU13";
    /** Usuario que consta en las trazas que genera el temporizador. */
    public static final String USUARIO_SISTEMA = "SISTEMA";

    private final IGeneracionCitasSeguimientoService servicio;
    private final IAuditoriaClinica auditoria;

    public GeneracionCitasSeguimientoServiceAuditado(IGeneracionCitasSeguimientoService servicio,
                                                     IAuditoriaClinica auditoria) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio es obligatorio");
        this.auditoria = Objects.requireNonNull(auditoria, "La auditoría es obligatoria");
    }

    @Override
    public ResultadoGeneracionSeguimiento generarNecesidadesVencidas() {
        ResultadoGeneracionSeguimiento resultado = servicio.generarNecesidadesVencidas();
        registrarCreadas(USUARIO_SISTEMA, resultado);
        return resultado;
    }

    @Override
    public ResultadoGeneracionSeguimiento generarAhora(String idAdministrativo) {
        ResultadoGeneracionSeguimiento resultado;
        try {
            resultado = servicio.generarAhora(idAdministrativo);
        } catch (SecurityException e) {
            registrar(idAdministrativo, null, null, OperacionClinica.CREAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        registrarCreadas(idAdministrativo, resultado);
        return resultado;
    }

    @Override
    public ResultadoNecesidadesCita consultarPendientes(String idAdministrativo) {
        ResultadoNecesidadesCita resultado;
        try {
            resultado = servicio.consultarPendientes(idAdministrativo);
        } catch (SecurityException e) {
            registrar(idAdministrativo, null, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (ResultadoNecesidadCita n : resultado.necesidades()) {
            registrar(idAdministrativo, n.idPaciente(), n.idNecesidad(),
                    OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    private void registrarCreadas(String idUsuario, ResultadoGeneracionSeguimiento resultado) {
        for (ResultadoNecesidadCita n : resultado.nuevas()) {
            registrar(idUsuario, n.idPaciente(), n.idNecesidad(), OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
        }
    }

    private void registrar(String idUsuario, String idPaciente, String idRecurso,
                           OperacionClinica operacion, ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, TipoRecursoClinico.NECESIDAD_CITA,
                idRecurso, operacion, resultado);
    }
}

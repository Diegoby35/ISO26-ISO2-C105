package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.cancelaciones.DatosCancelacion;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ICancelacionCitasService;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCancelacion;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCitaCancelable;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCitasPaciente;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;

/**
 * Decorador del CU26 que audita las consultas y cancelaciones de citas (CU35, D-22, D-30).
 *
 * <p>Consultar las citas de un paciente deja un CONSULTAR por cada cita cancelable mostrada (las cancelaciones
 * del historial ya se trazaron al hacerse) y cancelar deja un MODIFICAR sobre la cita. Si se deniega por permisos,
 * el paciente se toma del filtro o, al cancelar, del repositorio compartido de citas (solo lectura). Los errores
 * de datos o de estado no son accesos y no se trazan.
 */
public class CancelacionCitasServiceAuditado implements ICancelacionCitasService {

    static final String CASO_DE_USO = "CU26";

    private final ICancelacionCitasService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public CancelacionCitasServiceAuditado(ICancelacionCitasService servicio, IAuditoriaClinica auditoria,
                                           ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public ResultadoCitasPaciente consultarCitasPaciente(String idAdministrativo, String idPaciente) {
        ResultadoCitasPaciente resultado;
        try {
            resultado = servicio.consultarCitasPaciente(idAdministrativo, idPaciente);
        } catch (SecurityException e) {
            registrar(idAdministrativo, idPaciente, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (ResultadoCitaCancelable cita : resultado.cancelables()) {
            registrar(idAdministrativo, cita.idPaciente(), cita.idCita(), OperacionClinica.CONSULTAR,
                    ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public ResultadoCancelacion cancelarCita(String idAdministrativo, DatosCancelacion datos) {
        try {
            ResultadoCancelacion resultado = servicio.cancelarCita(idAdministrativo, datos);
            registrar(idAdministrativo, resultado.idPaciente(), resultado.idCita(), OperacionClinica.MODIFICAR,
                    ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            String idCita = datos == null ? null : datos.idCita();
            String idPaciente = idCita == null || idCita.isBlank() ? null
                    : citas.buscarPorId(idCita.strip()).map(Cita::getIdPaciente).orElse(null);
            registrar(idAdministrativo, idPaciente, idCita, OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private void registrar(String idUsuario, String idPaciente, String idCita, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, TipoRecursoClinico.CITA, idCita, operacion, resultado);
    }
}

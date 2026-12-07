package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.DatosSolicitudCancelacion;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ICancelacionCitasPacienteService;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoAgendaPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoCitaPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoSolicitudCancelacion;

/**
 * Decorador del CU04 que audita lo que hace el paciente con sus citas (CU35, D-22, D-39), igual que el del CU26:
 * consultar la agenda deja un CONSULTAR por cada cita pendiente mostrada (las cancelaciones ya se trazaron al
 * hacerse) y cancelar deja un MODIFICAR sobre la cita. Si se deniega por permisos, la traza va a nombre del
 * dueño de la cita (se lee del repositorio de citas, solo lectura). Los errores de datos o de estado no son
 * accesos y no se trazan.
 */
public class CancelacionCitasPacienteServiceAuditado implements ICancelacionCitasPacienteService {

    static final String CASO_DE_USO = "CU04";

    private final ICancelacionCitasPacienteService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public CancelacionCitasPacienteServiceAuditado(ICancelacionCitasPacienteService servicio,
                                                   IAuditoriaClinica auditoria, ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public ResultadoAgendaPaciente consultarAgenda(String idPaciente) {
        ResultadoAgendaPaciente agenda;
        try {
            agenda = servicio.consultarAgenda(idPaciente);
        } catch (SecurityException e) {
            registrar(idPaciente, idPaciente, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (ResultadoCitaPaciente cita : agenda.pendientes()) {
            registrar(idPaciente, agenda.idPaciente(), cita.idCita(), OperacionClinica.CONSULTAR,
                    ResultadoAcceso.PERMITIDO);
        }
        return agenda;
    }

    @Override
    public ResultadoSolicitudCancelacion solicitarCancelacion(String idPaciente, DatosSolicitudCancelacion datos) {
        try {
            ResultadoSolicitudCancelacion resultado = servicio.solicitarCancelacion(idPaciente, datos);
            registrar(idPaciente, idPaciente, resultado.idCita(), OperacionClinica.MODIFICAR,
                    ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            String idCita = datos == null || datos.idCita() == null || datos.idCita().isBlank() ? null
                    : datos.idCita().strip();
            String duenio = idCita == null ? idPaciente
                    : citas.buscarPorId(idCita).map(Cita::getIdPaciente).orElse(idPaciente);
            registrar(idPaciente, duenio, idCita, OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private void registrar(String idUsuario, String idPaciente, String idCita, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, TipoRecursoClinico.CITA, idCita, operacion, resultado);
    }
}

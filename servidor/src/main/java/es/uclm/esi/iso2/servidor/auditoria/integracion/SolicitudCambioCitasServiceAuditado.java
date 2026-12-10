package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.paciente.cambios.CitaCambiable;
import es.uclm.esi.iso2.servidor.paciente.cambios.DatosSolicitudCambio;
import es.uclm.esi.iso2.servidor.paciente.cambios.ISolicitudCambioCitasService;
import es.uclm.esi.iso2.servidor.paciente.cambios.ResultadoAgendaCambios;
import es.uclm.esi.iso2.servidor.paciente.cambios.ResultadoSolicitudCambio;

/**
 * Decorador del CU03 que audita lo que hace el paciente con sus citas (CU35, D-22, D-48), como el del CU04:
 * consultar la agenda deja un CONSULTAR por cada cita mostrada y pedir un cambio deja un CREAR sobre la cita (se
 * crea la petición; la cita no se modifica). Si se deniega por permisos, la traza va a nombre del dueño de la cita
 * (se lee del repositorio de citas, solo lectura). Los errores de datos o de estado no son accesos y no se trazan.
 */
public class SolicitudCambioCitasServiceAuditado implements ISolicitudCambioCitasService {

    static final String CASO_DE_USO = "CU03";

    private final ISolicitudCambioCitasService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public SolicitudCambioCitasServiceAuditado(ISolicitudCambioCitasService servicio, IAuditoriaClinica auditoria,
                                               ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public ResultadoAgendaCambios consultarAgenda(String idPaciente) {
        ResultadoAgendaCambios agenda;
        try {
            agenda = servicio.consultarAgenda(idPaciente);
        } catch (SecurityException e) {
            registrar(idPaciente, idPaciente, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (CitaCambiable cita : agenda.citas()) {
            registrar(idPaciente, agenda.idPaciente(), cita.idCita(), OperacionClinica.CONSULTAR,
                    ResultadoAcceso.PERMITIDO);
        }
        return agenda;
    }

    @Override
    public ResultadoSolicitudCambio solicitarCambio(String idPaciente, DatosSolicitudCambio datos) {
        try {
            ResultadoSolicitudCambio resultado = servicio.solicitarCambio(idPaciente, datos);
            registrar(idPaciente, idPaciente, resultado.idCita(), OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            String idCita = datos == null || datos.idCita() == null || datos.idCita().isBlank() ? null
                    : datos.idCita().strip();
            String duenio = idCita == null ? idPaciente
                    : citas.buscarPorId(idCita).map(Cita::getIdPaciente).orElse(idPaciente);
            registrar(idPaciente, duenio, idCita, OperacionClinica.CREAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private void registrar(String idUsuario, String idPaciente, String idCita, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, TipoRecursoClinico.CITA, idCita, operacion, resultado);
    }
}

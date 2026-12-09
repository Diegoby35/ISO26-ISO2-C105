package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.CitaConfirmable;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.IConfirmacionCitasService;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ResultadoAgendaConfirmaciones;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ResultadoConfirmacion;

/**
 * Decorador del CU02 que audita lo que hace el paciente con sus citas (CU35, D-22, D-45), igual que el del CU04:
 * consultar la agenda deja un CONSULTAR por cada cita mostrada y confirmar deja un MODIFICAR por cada cita
 * confirmada. Si se deniega por permisos, deja un DENEGADO por cada cita elegida, a nombre de su dueño (se lee del
 * repositorio de citas, solo lectura). Los errores de datos o de estado no son accesos y no se trazan.
 */
public class ConfirmacionCitasServiceAuditado implements IConfirmacionCitasService {

    static final String CASO_DE_USO = "CU02";

    private final IConfirmacionCitasService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public ConfirmacionCitasServiceAuditado(IConfirmacionCitasService servicio, IAuditoriaClinica auditoria,
                                            ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public ResultadoAgendaConfirmaciones consultarAgenda(String idPaciente) {
        ResultadoAgendaConfirmaciones agenda;
        try {
            agenda = servicio.consultarAgenda(idPaciente);
        } catch (SecurityException e) {
            registrar(idPaciente, idPaciente, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (CitaConfirmable cita : agenda.citas()) {
            registrar(idPaciente, agenda.idPaciente(), cita.idCita(), OperacionClinica.CONSULTAR,
                    ResultadoAcceso.PERMITIDO);
        }
        return agenda;
    }

    @Override
    public ResultadoConfirmacion confirmar(String idPaciente, List<String> idsCitas) {
        ResultadoConfirmacion resultado;
        try {
            resultado = servicio.confirmar(idPaciente, idsCitas);
        } catch (SecurityException e) {
            Set<String> elegidas = new LinkedHashSet<>();
            if (idsCitas != null) {
                idsCitas.stream().filter(id -> id != null && !id.isBlank()).map(String::strip).forEach(elegidas::add);
            }
            if (elegidas.isEmpty()) {
                registrar(idPaciente, idPaciente, null, OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
            }
            for (String idCita : elegidas) {
                String duenio = citas.buscarPorId(idCita).map(Cita::getIdPaciente).orElse(idPaciente);
                registrar(idPaciente, duenio, idCita, OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
            }
            throw e;
        }
        for (CitaConfirmable cita : resultado.confirmadas()) {
            registrar(idPaciente, idPaciente, cita.idCita(), OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    private void registrar(String idUsuario, String idPaciente, String idCita, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, TipoRecursoClinico.CITA, idCita, operacion, resultado);
    }
}

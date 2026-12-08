package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.paciente.citas.FiltroCitas;
import es.uclm.esi.iso2.servidor.paciente.citas.IConsultaCitasPacienteService;
import es.uclm.esi.iso2.servidor.paciente.citas.ResultadoCita;
import es.uclm.esi.iso2.servidor.paciente.citas.ResultadoCitasProgramadas;

/**
 * Decorador del CU01 que audita las consultas del paciente a sus citas (CU35, D-22, D-41), igual que el CU07:
 * que el paciente lea sus propios datos también es un acceso y queda trazado.
 *
 * <ul>
 *   <li>consultar las citas deja un CONSULTAR de la CITA por cada cita mostrada, en cualquiera de los bloques;</li>
 *   <li>un acceso rechazado por permisos queda como DENEGADO, a nombre del paciente pedido y sin cita;</li>
 *   <li>un filtro no válido es un error de datos, no un acceso, y no se traza.</li>
 * </ul>
 */
public class ConsultaCitasPacienteServiceAuditado implements IConsultaCitasPacienteService {

    static final String CASO_DE_USO = "CU01";

    private final IConsultaCitasPacienteService servicio;
    private final IAuditoriaClinica auditoria;

    public ConsultaCitasPacienteServiceAuditado(IConsultaCitasPacienteService servicio, IAuditoriaClinica auditoria) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
    }

    @Override
    public ResultadoCitasProgramadas consultarCitas(String idPaciente, FiltroCitas filtro) {
        ResultadoCitasProgramadas resultado;
        try {
            resultado = servicio.consultarCitas(idPaciente, filtro);
        } catch (SecurityException e) {
            auditoria.registrar(CASO_DE_USO, idPaciente, idPaciente, TipoRecursoClinico.CITA, null,
                    OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        List<ResultadoCita> mostradas = Stream.of(resultado.proximas(), resultado.realizadas(), resultado.otras())
                .flatMap(List::stream).toList();
        for (ResultadoCita cita : mostradas) {
            auditoria.registrar(CASO_DE_USO, idPaciente, resultado.idPaciente(), TipoRecursoClinico.CITA,
                    cita.idCita(), OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }
}

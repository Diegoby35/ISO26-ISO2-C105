package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.paciente.encuestas.DatosEncuesta;
import es.uclm.esi.iso2.servidor.paciente.encuestas.IEncuestaSatisfaccionService;
import es.uclm.esi.iso2.servidor.paciente.encuestas.PruebaEncuesta;
import es.uclm.esi.iso2.servidor.paciente.encuestas.ResultadoEncuestas;
import es.uclm.esi.iso2.servidor.paciente.encuestas.ResultadoRespuestaEncuesta;

/**
 * Decorador del CU09 que audita lo que hace el paciente con las encuestas de sus pruebas (CU35, D-22, D-57), como
 * el del CU03: consultar deja un CONSULTAR de la CITA por cada prueba mostrada y responder deja un CREAR sobre la
 * prueba (se crea la respuesta; la prueba no cambia). Si se deniega por permisos, la traza va a nombre del dueño
 * de la prueba (se lee del repositorio de citas, solo lectura). Los errores de datos o de estado no se trazan.
 */
public class EncuestaSatisfaccionServiceAuditado implements IEncuestaSatisfaccionService {

    static final String CASO_DE_USO = "CU09";

    private final IEncuestaSatisfaccionService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public EncuestaSatisfaccionServiceAuditado(IEncuestaSatisfaccionService servicio, IAuditoriaClinica auditoria,
                                               ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public ResultadoEncuestas consultarEncuestas(String idPaciente) {
        ResultadoEncuestas resultado;
        try {
            resultado = servicio.consultarEncuestas(idPaciente);
        } catch (SecurityException e) {
            registrar(idPaciente, idPaciente, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (PruebaEncuesta prueba : resultado.pruebas()) {
            registrar(idPaciente, resultado.idPaciente(), prueba.idPrueba(), OperacionClinica.CONSULTAR,
                    ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public ResultadoRespuestaEncuesta responder(String idPaciente, DatosEncuesta datos) {
        try {
            ResultadoRespuestaEncuesta resultado = servicio.responder(idPaciente, datos);
            registrar(idPaciente, idPaciente, resultado.prueba().idPrueba(), OperacionClinica.CREAR,
                    ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            String idPrueba = datos == null || datos.idPrueba() == null || datos.idPrueba().isBlank() ? null
                    : datos.idPrueba().strip();
            String duenio = idPrueba == null ? idPaciente
                    : citas.buscarPorId(idPrueba).map(Cita::getIdPaciente).orElse(idPaciente);
            registrar(idPaciente, duenio, idPrueba, OperacionClinica.CREAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private void registrar(String idUsuario, String idPaciente, String idPrueba, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, TipoRecursoClinico.CITA, idPrueba, operacion, resultado);
    }
}

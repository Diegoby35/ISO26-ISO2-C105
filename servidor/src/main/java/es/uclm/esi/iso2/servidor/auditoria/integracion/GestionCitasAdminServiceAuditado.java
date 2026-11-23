package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.servidor.administracion.citas.DatosCrearCita;
import es.uclm.esi.iso2.servidor.administracion.citas.IGestionCitasAdminService;
import es.uclm.esi.iso2.servidor.administracion.citas.ResultadoCita;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;

/**
 * Decorador del CU25 que audita cada operación del administrativo sobre las citas de un paciente
 * (CU35, D-20). Implementa el mismo contrato y delega en el servicio real, así que el CU25 no cambia.
 *
 * <p>Programar es CREAR; reprogramar, marcar como realizada y cancelar son MODIFICAR (la cita no se borra,
 * D-12); consultar una cita o el historial es CONSULTAR. Si se rechaza por permisos se registra como
 * DENEGADA, consultando (solo lectura) el repositorio compartido de citas para saber de qué paciente era.
 */
public class GestionCitasAdminServiceAuditado implements IGestionCitasAdminService {

    static final String CASO_DE_USO = "CU25";

    private final IGestionCitasAdminService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public GestionCitasAdminServiceAuditado(IGestionCitasAdminService servicio, IAuditoriaClinica auditoria,
                                            ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public ResultadoCita programarCita(String idUsuarioAdmin, DatosCrearCita datos) {
        String idPaciente = datos == null ? null : datos.getIdPaciente();
        try {
            ResultadoCita resultado = servicio.programarCita(idUsuarioAdmin, datos);
            registrar(idUsuarioAdmin, idPaciente, resultado.getIdCita(), OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            registrar(idUsuarioAdmin, idPaciente, null, OperacionClinica.CREAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    @Override
    public ResultadoCita reprogramarCita(String idUsuarioAdmin, String idCita, LocalDateTime nuevaFechaHora) {
        return auditar(idUsuarioAdmin, idCita, OperacionClinica.MODIFICAR,
                () -> servicio.reprogramarCita(idUsuarioAdmin, idCita, nuevaFechaHora));
    }

    @Override
    public ResultadoCita marcarCitaRealizada(String idUsuarioAdmin, String idCita) {
        return auditar(idUsuarioAdmin, idCita, OperacionClinica.MODIFICAR,
                () -> servicio.marcarCitaRealizada(idUsuarioAdmin, idCita));
    }

    @Override
    public ResultadoCita cancelarCita(String idUsuarioAdmin, String idCita) {
        return auditar(idUsuarioAdmin, idCita, OperacionClinica.MODIFICAR,
                () -> servicio.cancelarCita(idUsuarioAdmin, idCita));
    }

    @Override
    public ResultadoCita consultarCita(String idUsuarioAdmin, String idCita) {
        return auditar(idUsuarioAdmin, idCita, OperacionClinica.CONSULTAR,
                () -> servicio.consultarCita(idUsuarioAdmin, idCita));
    }

    @Override
    public List<ResultadoCita> consultarHistorialPaciente(String idUsuarioAdmin, String idPaciente) {
        List<ResultadoCita> resultado;
        try {
            resultado = servicio.consultarHistorialPaciente(idUsuarioAdmin, idPaciente);
        } catch (SecurityException e) {
            registrar(idUsuarioAdmin, idPaciente, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        // Una traza por cita mostrada del historial
        for (ResultadoCita cita : resultado) {
            registrar(idUsuarioAdmin, cita.getIdPaciente(), cita.getIdCita(), OperacionClinica.CONSULTAR,
                    ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    private ResultadoCita auditar(String idUsuarioAdmin, String idCita, OperacionClinica operacion,
                                  Supplier<ResultadoCita> llamada) {
        try {
            ResultadoCita resultado = llamada.get();
            registrar(idUsuarioAdmin, resultado.getIdPaciente(), resultado.getIdCita(), operacion, ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            registrar(idUsuarioAdmin, pacienteDe(idCita), idCita, operacion, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private String pacienteDe(String idCita) {
        return citas.buscarPorId(idCita).map(Cita::getIdPaciente).orElse(null);
    }

    private void registrar(String idUsuario, String idPaciente, String idCita, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, TipoRecursoClinico.CITA, idCita, operacion, resultado);
    }
}

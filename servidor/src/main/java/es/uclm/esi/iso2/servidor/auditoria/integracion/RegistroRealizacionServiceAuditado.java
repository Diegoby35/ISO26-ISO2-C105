package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.medico.realizacion.DatosRealizacion;
import es.uclm.esi.iso2.servidor.medico.realizacion.IRegistroRealizacionService;
import es.uclm.esi.iso2.servidor.medico.realizacion.ResultadoRealizacion;

/**
 * Decorador del CU20 que audita cada acceso del médico a la cita de una prueba para registrar su realización
 * (CU35, D-22). Implementa el mismo contrato y delega en el servicio real, así que el CU20 no cambia.
 *
 * <p>Abrir la cita es CONSULTAR y registrar la realización es MODIFICAR (la cita pasa a REALIZADA). Como el
 * resultado del CU20 no lleva el paciente (D-05), se obtiene consultando (solo lectura) el repositorio
 * compartido de citas, tanto si se permite como si se deniega por permisos. Los errores de datos o de estado
 * no son accesos y no se trazan.
 */
public class RegistroRealizacionServiceAuditado implements IRegistroRealizacionService {

    static final String CASO_DE_USO = "CU20";

    private final IRegistroRealizacionService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public RegistroRealizacionServiceAuditado(IRegistroRealizacionService servicio, IAuditoriaClinica auditoria,
                                              ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public ResultadoRealizacion consultarCita(String idMedico, String idCita) {
        return auditar(idMedico, idCita, OperacionClinica.CONSULTAR, () -> servicio.consultarCita(idMedico, idCita));
    }

    @Override
    public ResultadoRealizacion registrarRealizacion(String idMedico, DatosRealizacion datos) {
        String idCita = datos == null ? null : datos.idCita();
        return auditar(idMedico, idCita, OperacionClinica.MODIFICAR,
                () -> servicio.registrarRealizacion(idMedico, datos));
    }

    private ResultadoRealizacion auditar(String idMedico, String idCita, OperacionClinica operacion,
                                         Supplier<ResultadoRealizacion> llamada) {
        try {
            ResultadoRealizacion resultado = llamada.get();
            registrar(idMedico, resultado.idCita(), operacion, ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            registrar(idMedico, idCita, operacion, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private void registrar(String idMedico, String idCita, OperacionClinica operacion, ResultadoAcceso resultado) {
        String idPaciente = idCita == null || idCita.isBlank() ? null
                : citas.buscarPorId(idCita.strip()).map(Cita::getIdPaciente).orElse(null);
        auditoria.registrar(CASO_DE_USO, idMedico, idPaciente, TipoRecursoClinico.CITA, idCita, operacion, resultado);
    }
}

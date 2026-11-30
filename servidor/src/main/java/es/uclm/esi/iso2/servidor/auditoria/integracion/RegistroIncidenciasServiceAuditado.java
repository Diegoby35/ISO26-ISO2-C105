package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPrueba;
import es.uclm.esi.iso2.servidor.medico.incidencias.DatosIncidencia;
import es.uclm.esi.iso2.servidor.medico.incidencias.IRegistroIncidenciasService;
import es.uclm.esi.iso2.servidor.medico.incidencias.ResultadoIncidencias;

/**
 * Decorador del CU21 que audita cada acceso del médico a las incidencias de una prueba (CU35, D-22, D-35).
 * Implementa el mismo contrato y delega en el servicio real, así que el CU21 no cambia.
 *
 * <p>Consultar deja un CONSULTAR sobre la cita y otro por cada incidencia mostrada; registrar deja un CREAR
 * sobre la incidencia nueva. Lo rechazado por permisos queda DENEGADO. Como el resultado no lleva el paciente
 * (D-05), se obtiene del repositorio compartido de citas (solo lectura). Los errores de datos o de estado no son
 * accesos y no se trazan.
 */
public class RegistroIncidenciasServiceAuditado implements IRegistroIncidenciasService {

    static final String CASO_DE_USO = "CU21";

    private final IRegistroIncidenciasService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public RegistroIncidenciasServiceAuditado(IRegistroIncidenciasService servicio, IAuditoriaClinica auditoria,
                                              ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public ResultadoIncidencias consultarPrueba(String idMedico, String idCita) {
        ResultadoIncidencias resultado;
        try {
            resultado = servicio.consultarPrueba(idMedico, idCita);
        } catch (SecurityException e) {
            registrar(idMedico, idCita, TipoRecursoClinico.CITA, idCita, OperacionClinica.CONSULTAR,
                    ResultadoAcceso.DENEGADO);
            throw e;
        }
        registrar(idMedico, resultado.idCita(), TipoRecursoClinico.CITA, resultado.idCita(),
                OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        for (IncidenciaPrueba incidencia : resultado.incidencias()) {
            registrar(idMedico, resultado.idCita(), TipoRecursoClinico.INCIDENCIA_PRUEBA, incidencia.idIncidencia(),
                    OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public ResultadoIncidencias registrarIncidencia(String idMedico, DatosIncidencia datos) {
        String idCita = datos == null ? null : datos.idCita();
        ResultadoIncidencias resultado;
        try {
            resultado = servicio.registrarIncidencia(idMedico, datos);
        } catch (SecurityException e) {
            registrar(idMedico, idCita, TipoRecursoClinico.INCIDENCIA_PRUEBA, null, OperacionClinica.CREAR,
                    ResultadoAcceso.DENEGADO);
            throw e;
        }
        String nueva = resultado.incidencias().isEmpty() ? null : resultado.incidencias().get(0).idIncidencia();
        registrar(idMedico, resultado.idCita(), TipoRecursoClinico.INCIDENCIA_PRUEBA, nueva, OperacionClinica.CREAR,
                ResultadoAcceso.PERMITIDO);
        return resultado;
    }

    private void registrar(String idMedico, String idCita, TipoRecursoClinico tipo, String idRecurso,
                           OperacionClinica operacion, ResultadoAcceso resultado) {
        String idPaciente = idCita == null || idCita.isBlank() ? null
                : citas.buscarPorId(idCita.strip()).map(Cita::getIdPaciente).orElse(null);
        auditoria.registrar(CASO_DE_USO, idMedico, idPaciente, tipo, idRecurso, operacion, resultado);
    }
}

package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.incidencias.DatosCierreIncidencia;
import es.uclm.esi.iso2.servidor.administracion.incidencias.IGestionIncidenciasPacienteService;
import es.uclm.esi.iso2.servidor.administracion.incidencias.IncidenciaAdmision;
import es.uclm.esi.iso2.servidor.administracion.incidencias.ResultadoBandejaIncidencias;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaPacienteRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPaciente;

/**
 * Decorador del CU08 (parte de Admisión) que audita el acceso a las incidencias de los pacientes (CU35, D-22, D-53):
 * consultar la bandeja deja un CONSULTAR por cada incidencia mostrada, a nombre de su paciente (uno sin recurso ni
 * paciente si no hay ninguna), y cerrar una deja un MODIFICAR. Si se deniega por permisos, la traza de cerrar va a
 * nombre del paciente de la incidencia, si existe (se lee del registro, solo lectura). Los errores de datos o de estado
 * no se trazan.
 */
public class GestionIncidenciasPacienteServiceAuditado implements IGestionIncidenciasPacienteService {

    static final String CASO_DE_USO = "CU08";

    private final IGestionIncidenciasPacienteService servicio;
    private final IAuditoriaClinica auditoria;
    private final IIncidenciaPacienteRepository incidencias;

    public GestionIncidenciasPacienteServiceAuditado(IGestionIncidenciasPacienteService servicio,
                                                     IAuditoriaClinica auditoria,
                                                     IIncidenciaPacienteRepository incidencias) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.incidencias = Objects.requireNonNull(incidencias);
    }

    @Override
    public ResultadoBandejaIncidencias consultarIncidencias(String idAdministrativo) {
        ResultadoBandejaIncidencias bandeja;
        try {
            bandeja = servicio.consultarIncidencias(idAdministrativo);
        } catch (SecurityException e) {
            registrar(idAdministrativo, null, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        if (bandeja.abiertas().isEmpty() && bandeja.cerradas().isEmpty()) {
            registrar(idAdministrativo, null, null, OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        bandeja.abiertas().forEach(i -> registrar(idAdministrativo, i.idPaciente(), i.idIncidencia(),
                OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO));
        bandeja.cerradas().forEach(i -> registrar(idAdministrativo, i.idPaciente(), i.idIncidencia(),
                OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO));
        return bandeja;
    }

    @Override
    public IncidenciaAdmision cerrarIncidencia(String idAdministrativo, DatosCierreIncidencia datos) {
        try {
            IncidenciaAdmision cerrada = servicio.cerrarIncidencia(idAdministrativo, datos);
            registrar(idAdministrativo, cerrada.idPaciente(), cerrada.idIncidencia(), OperacionClinica.MODIFICAR,
                    ResultadoAcceso.PERMITIDO);
            return cerrada;
        } catch (SecurityException e) {
            String idIncidencia = datos == null || datos.idIncidencia() == null || datos.idIncidencia().isBlank()
                    ? null : datos.idIncidencia().strip();
            String paciente = incidencias.buscarPorId(idIncidencia).map(IncidenciaPaciente::idPaciente).orElse(null);
            registrar(idAdministrativo, paciente, paciente == null ? null : idIncidencia, OperacionClinica.MODIFICAR,
                    ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private void registrar(String idUsuario, String idPaciente, String idIncidencia, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, TipoRecursoClinico.INCIDENCIA_PACIENTE, idIncidencia,
                operacion, resultado);
    }
}

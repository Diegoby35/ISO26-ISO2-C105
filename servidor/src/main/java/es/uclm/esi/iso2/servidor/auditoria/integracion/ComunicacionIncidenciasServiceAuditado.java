package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.paciente.incidencias.DatosIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.IComunicacionIncidenciasService;
import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciasPaciente;

/**
 * Decorador del CU08 (parte del paciente) que audita sus incidencias (CU35, D-22, D-53), como el del CU06: consultar
 * deja un CONSULTAR por cada incidencia mostrada (uno sin recurso si no tiene ninguna) y comunicar una deja un CREAR
 * sobre la incidencia nueva. Si se deniega por permisos, la traza va a nombre del dueño de la cita (se lee del
 * repositorio de citas, solo lectura). Los errores de datos o de estado no son accesos y no se trazan.
 */
public class ComunicacionIncidenciasServiceAuditado implements IComunicacionIncidenciasService {

    static final String CASO_DE_USO = "CU08";

    private final IComunicacionIncidenciasService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public ComunicacionIncidenciasServiceAuditado(IComunicacionIncidenciasService servicio,
                                                  IAuditoriaClinica auditoria, ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public ResultadoIncidenciasPaciente consultarIncidencias(String idPaciente) {
        ResultadoIncidenciasPaciente resultado;
        try {
            resultado = servicio.consultarIncidencias(idPaciente);
        } catch (SecurityException e) {
            registrar(idPaciente, idPaciente, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        if (resultado.incidencias().isEmpty()) {
            registrar(idPaciente, resultado.idPaciente(), null, OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        for (ResultadoIncidenciaPaciente incidencia : resultado.incidencias()) {
            registrar(idPaciente, resultado.idPaciente(), incidencia.idIncidencia(), OperacionClinica.CONSULTAR,
                    ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public ResultadoIncidenciaPaciente comunicarIncidencia(String idPaciente, DatosIncidenciaPaciente datos) {
        try {
            ResultadoIncidenciaPaciente resultado = servicio.comunicarIncidencia(idPaciente, datos);
            registrar(idPaciente, idPaciente, resultado.idIncidencia(), OperacionClinica.CREAR,
                    ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            String idCita = datos == null || datos.idCita() == null || datos.idCita().isBlank() ? null
                    : datos.idCita().strip();
            String duenio = idCita == null ? idPaciente
                    : citas.buscarPorId(idCita).map(Cita::getIdPaciente).orElse(idPaciente);
            registrar(idPaciente, duenio, null, OperacionClinica.CREAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private void registrar(String idUsuario, String idPaciente, String idIncidencia, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, TipoRecursoClinico.INCIDENCIA_PACIENTE, idIncidencia,
                operacion, resultado);
    }
}

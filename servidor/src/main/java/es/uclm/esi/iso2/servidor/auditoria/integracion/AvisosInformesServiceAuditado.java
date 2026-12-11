package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.paciente.informes.IAvisosInformesService;
import es.uclm.esi.iso2.servidor.paciente.informes.ResultadoAvisoInforme;
import es.uclm.esi.iso2.servidor.paciente.informes.ResultadoProcesamientoAvisos;

/**
 * Decorador de auditoría clínica (D-22) para el CU06 - Notificación de disponibilidad de informes (D-49).
 *
 * <ul>
 *   <li>cada aviso que envía el sistema deja un CREAR del AVISO_INFORME con el usuario {@code SISTEMA};</li>
 *   <li>consultar los avisos deja un CONSULTAR por aviso mostrado (uno sin recurso si no hay ninguno);</li>
 *   <li>marcar un aviso como leído deja un MODIFICAR;</li>
 *   <li>los accesos rechazados por permisos quedan como DENEGADO. Al marcar, un aviso que no existe y uno de otro
 *       paciente dan el mismo error, así que la traza no dice de quién es: lleva el identificador pedido.</li>
 * </ul>
 * <p>Leer el informe desde el aviso lo audita el CU07, que es quien lo muestra. Los errores de datos no son accesos
 * y no se trazan.</p>
 */
public class AvisosInformesServiceAuditado implements IAvisosInformesService {

    static final String CASO_DE_USO = "CU06";
    static final String USUARIO_SISTEMA = "SISTEMA";

    private final IAvisosInformesService servicio;
    private final IAuditoriaClinica auditoria;

    public AvisosInformesServiceAuditado(IAvisosInformesService servicio, IAuditoriaClinica auditoria) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
    }

    @Override
    public ResultadoProcesamientoAvisos procesarInformesDisponibles(CanalNotificacion canal) {
        ResultadoProcesamientoAvisos resultado = servicio.procesarInformesDisponibles(canal);
        for (ResultadoAvisoInforme aviso : resultado.avisosEnviados()) {
            registrar(USUARIO_SISTEMA, aviso.idPaciente(), aviso.idAviso(), OperacionClinica.CREAR,
                    ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public List<ResultadoAvisoInforme> consultarAvisos(String idPaciente) {
        List<ResultadoAvisoInforme> lista;
        try {
            lista = servicio.consultarAvisos(idPaciente);
        } catch (SecurityException e) {
            registrar(idPaciente, idPaciente, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        if (lista.isEmpty()) {
            registrar(idPaciente, idPaciente, null, OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        for (ResultadoAvisoInforme aviso : lista) {
            registrar(idPaciente, aviso.idPaciente(), aviso.idAviso(), OperacionClinica.CONSULTAR,
                    ResultadoAcceso.PERMITIDO);
        }
        return lista;
    }

    @Override
    public ResultadoAvisoInforme marcarComoLeido(String idPaciente, String idAviso) {
        ResultadoAvisoInforme aviso;
        try {
            aviso = servicio.marcarComoLeido(idPaciente, idAviso);
        } catch (SecurityException e) {
            String pedido = idAviso == null || idAviso.isBlank() ? null : idAviso.strip();
            registrar(idPaciente, null, pedido, OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        registrar(idPaciente, aviso.idPaciente(), aviso.idAviso(), OperacionClinica.MODIFICAR,
                ResultadoAcceso.PERMITIDO);
        return aviso;
    }

    private void registrar(String usuario, String paciente, String idAviso, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, usuario, paciente, TipoRecursoClinico.AVISO_INFORME, idAviso, operacion,
                resultado);
    }
}

package es.uclm.esi.iso2.cliente.web.administrador.auditoria;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.format.DateTimeFormatter;

import es.uclm.esi.iso2.servidor.administrador.auditoria.ResultadoAuditoria;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;

/**
 * Vista del CU35: formulario de búsqueda por paciente y tabla con sus accesos a datos clínicos. Es solo de
 * lectura: no hay ningún botón para cambiar o borrar trazas. Todo texto que viene de fuera se escapa.
 */
public final class VistaAuditoriaHtml {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private VistaAuditoriaHtml() {
    }

    /**
     * Página de la auditoría: el formulario con lo que escribió el administrador y, si ya se consultó, el
     * resultado o el error.
     *
     * @param respuesta resultado de la consulta, o null si todavía no se ha consultado
     */
    public static String busqueda(String idAdministrador, String idPaciente, String desde, String hasta,
                                  RespuestaAuditoria respuesta) {
        StringBuilder html = new StringBuilder(cabecera("Auditoría de accesos a datos clínicos"))
                .append("<p>Quién ha visto, descargado, creado o modificado datos clínicos de un paciente. ")
                .append("Las trazas no se pueden modificar ni borrar.</p>\n")
                .append("<form method=\"get\" action=\"").append(AuditoriaHttp.RUTA_AUDITORIA).append("\">\n")
                .append(campo("idAdministrador", "Administrador (identificador del SSO simulado)", idAdministrador))
                .append(campo("idPaciente", "Paciente (historia clínica)", idPaciente))
                .append(campo("desde", "Desde (opcional)", "date", desde))
                .append(campo("hasta", "Hasta (opcional)", "date", hasta))
                .append("<button type=\"submit\">Consultar accesos</button>\n</form>\n");
        if (respuesta != null) {
            html.append(respuesta.esCorrecta() ? tabla(respuesta.resultado()) : error(titulo(respuesta), respuesta.mensaje()));
        }
        return html.append(pie()).toString();
    }

    /** Enlace a la auditoría de un paciente, por si otro caso de uso quiere enlazar con ella. */
    public static String enlaceAuditoria(String idAdministrador, String idPaciente) {
        return AuditoriaHttp.RUTA_AUDITORIA + "?idAdministrador=" + url(idAdministrador) + "&amp;idPaciente=" + url(idPaciente);
    }

    private static String tabla(ResultadoAuditoria resultado) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Accesos a los datos de ")
                .append(escapar(resultado.idPaciente())).append("</h2>\n");
        if (resultado.accesos().isEmpty()) {
            return html.append("<p>No hay accesos registrados con esos criterios.</p>\n</section>\n").toString();
        }
        html.append("<p>").append(resultado.accesos().size()).append(" accesos, de ellos ")
                .append(resultado.accesosDenegados()).append(" denegados.</p>\n")
                .append("<table>\n<tr><th>Fecha y hora</th><th>Usuario</th><th>Caso de uso</th><th>Operación</th>")
                .append("<th>Dato</th><th>Identificador</th><th>Resultado</th></tr>\n");
        for (AccesoClinico acceso : resultado.accesos()) {
            html.append("<tr><td>").append(acceso.fechaHora().format(FECHA_HORA))
                    .append("</td><td>").append(escapar(acceso.idUsuario()))
                    .append("</td><td>").append(escapar(acceso.casoDeUso()))
                    .append("</td><td>").append(acceso.operacion())
                    .append("</td><td>").append(acceso.recurso())
                    .append("</td><td>").append(escapar(acceso.idRecurso() == null ? "-" : acceso.idRecurso()))
                    .append("</td><td>").append(acceso.denegado()
                            ? "<strong class=\"error\">DENEGADO</strong>" : "PERMITIDO")
                    .append("</td></tr>\n");
        }
        return html.append("</table>\n</section>\n").toString();
    }

    private static String titulo(RespuestaAuditoria respuesta) {
        return switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }
}

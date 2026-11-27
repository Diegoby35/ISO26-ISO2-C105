package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;

import java.time.format.DateTimeFormatter;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaGestionSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/** Vista de solo lectura del CU15. Solo muestra solicitudes que el servidor autorizó al médico consultar. */
public final class VistaConsultaSolicitudesHtml {

    static final String SIN_SOLICITUDES = "No hay solicitudes con esos filtros.";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaConsultaSolicitudesHtml() {
    }

    public static String consulta(FormularioConsultaSolicitudes formulario, RespuestaConsultaSolicitudes respuesta) {
        StringBuilder html = new StringBuilder(cabecera("Consultar solicitudes de pruebas"))
                .append(formulario(formulario));
        if (respuesta != null) {
            html.append(respuesta.esCorrecta() ? listado(respuesta) : error(respuesta));
        }
        return html.append(pie()).toString();
    }

    private static String formulario(FormularioConsultaSolicitudes formulario) {
        StringBuilder html = new StringBuilder("<form method=\"get\" action=\"")
                .append(ConsultaSolicitudesHttp.RUTA_CONSULTA_SOLICITUDES).append("\">\n")
                .append(campo("idMedico", "Médico (identificador del SSO simulado)", formulario.idMedico()))
                .append(campo("filtroPaciente", "Paciente (identificador, opcional)", formulario.filtroPaciente()))
                .append(campo("fechaInicio", "Desde", "date", formulario.fechaInicio()))
                .append(campo("fechaFin", "Hasta", "date", formulario.fechaFin()))
                .append("<label for=\"estado\">Estado</label>\n<select id=\"estado\" name=\"estado\">\n")
                .append("<option value=\"\">Todos</option>\n");
        for (EstadoSolicitud estado : EstadoSolicitud.values()) {
            html.append("<option value=\"").append(estado).append('"')
                    .append(estado.name().equalsIgnoreCase(formulario.estado()) ? " selected" : "").append('>')
                    .append(estado).append("</option>\n");
        }
        return html.append("</select>\n<button type=\"submit\">Consultar solicitudes</button>\n</form>\n").toString();
    }

    private static String listado(RespuestaConsultaSolicitudes respuesta) {
        if (respuesta.solicitudes().isEmpty()) {
            return "<p>" + SIN_SOLICITUDES + "</p>\n";
        }
        StringBuilder html = new StringBuilder("<p>Solicitudes encontradas: ")
                .append(respuesta.solicitudes().size()).append("</p>\n")
                .append("<table>\n<tr><th>Solicitud</th><th>Fecha</th><th>Paciente</th><th>Prueba</th>")
                .append("<th>Prioridad</th><th>Estado</th></tr>\n");
        for (SolicitudPruebaDiagnostica solicitud : respuesta.solicitudes()) {
            html.append("<tr><td>").append(escapar(solicitud.idSolicitud())).append("</td><td>")
                    .append(solicitud.fechaSolicitud().format(FECHA)).append("</td><td>")
                    .append(escapar(solicitud.idPaciente())).append("</td><td>")
                    .append(escapar(solicitud.codigoTipoPrueba())).append("</td><td>")
                    .append(solicitud.prioridad()).append("</td><td>").append(solicitud.estado())
                    .append("</td></tr>\n");
        }
        return html.append("</table>\n").toString();
    }

    private static String error(RespuestaConsultaSolicitudes respuesta) {
        String titulo = respuesta.tipoError() == TipoError.PERMISOS ? "Sin permisos" : "Revise los datos";
        return PaginaHtml.error(titulo, respuesta.mensaje())
                + "<p><a href=\"" + ConsultaSolicitudesHttp.RUTA_CONSULTA_SOLICITUDES
                + "\">Empezar una consulta nueva</a></p>\n";
    }
}

package es.uclm.esi.iso2.cliente.web.medico.agendas;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.medico.agendas.ResultadoAgenda;
import es.uclm.esi.iso2.servidor.medico.agendas.ResultadoConsultaAgendas;

/**
 * Vista del CU17: formulario de filtros y listado de las agendas de realización disponibles. Cada agenda
 * enlaza con su detalle del CU16 mediante {@link VistaAgendasHtml#enlaceAgenda} (D-18).
 * Todo texto que viene de fuera se escapa antes de insertarlo en la página.
 */
public final class VistaConsultaAgendasHtml {

    static final String SIN_AGENDAS = "No hay agendas disponibles con esos filtros.";

    private VistaConsultaAgendasHtml() {
    }

    /**
     * Página de la consulta: el formulario con lo que escribió el médico y, debajo, el resultado.
     *
     * @param formulario filtros introducidos, para dejarlos rellenados
     * @param respuesta  agendas o error devueltos; null si todavía no se ha consultado
     */
    public static String consulta(FormularioConsultaAgendas formulario, RespuestaConsultaAgendas respuesta) {
        StringBuilder html = new StringBuilder(cabecera("Consultar agendas de realización"))
                .append(formulario(formulario));
        if (respuesta != null) {
            html.append(respuesta.esCorrecta() ? listado(formulario.idMedico(), respuesta.resultado()) : error(respuesta));
        }
        return html.append(pie()).toString();
    }

    private static String formulario(FormularioConsultaAgendas formulario) {
        StringBuilder html = new StringBuilder("<form method=\"get\" action=\"")
                .append(ConsultaAgendasHttp.RUTA_CONSULTA_AGENDAS).append("\">\n")
                .append(campo("idMedico", "Médico (identificador del SSO simulado)", formulario.idMedico()))
                .append(campo("desde", "Desde (si se deja vacío, hoy)", "date", formulario.desde()))
                .append(campo("hasta", "Hasta (si se deja vacío, sin límite)", "date", formulario.hasta()))
                .append("<label for=\"modalidad\">Modalidad</label>\n<select id=\"modalidad\" name=\"modalidad\">\n")
                .append("<option value=\"\">Todas</option>\n");
        for (Modalidad modalidad : Modalidad.values()) {
            html.append("<option value=\"").append(modalidad).append('"')
                    .append(modalidad.name().equals(formulario.modalidad()) ? " selected" : "").append('>')
                    .append(modalidad).append("</option>\n");
        }
        return html.append("</select>\n")
                .append(campo("codigoTipoPrueba", "Tipo de prueba (código del catálogo)", formulario.codigoTipoPrueba()))
                .append(campo("idSalaOEquipo", "Sala o equipo", formulario.idSalaOEquipo()))
                .append("<button type=\"submit\">Consultar agendas</button>\n</form>\n").toString();
    }

    private static String listado(String idMedico, ResultadoConsultaAgendas resultado) {
        if (resultado.estaVacio()) {
            return "<p>" + SIN_AGENDAS + "</p>\n";
        }
        StringBuilder html = new StringBuilder("<p>Agendas encontradas: ").append(resultado.agendas().size())
                .append(" · Huecos libres en total: ").append(resultado.totalHuecosLibres()).append("</p>\n")
                .append("<table>\n<tr><th>Fecha</th><th>Horario</th><th>Sala o equipo</th><th>Modalidad</th>")
                .append("<th>Responsable</th><th>Huecos libres</th><th></th></tr>\n");
        for (ResultadoAgenda agenda : resultado.agendas()) {
            html.append("<tr><td>").append(agenda.fecha()).append("</td><td>").append(horario(agenda))
                    .append("</td><td>").append(escapar(agenda.idSalaOEquipo())).append("</td><td>")
                    .append(agenda.modalidad()).append("</td><td>").append(escapar(agenda.idMedicoResponsable()))
                    .append("</td><td>").append(agenda.huecosLibres()).append(" / ").append(agenda.huecos().size())
                    .append("</td><td><a href=\"").append(VistaAgendasHtml.enlaceAgenda(idMedico, agenda.idAgenda()))
                    .append("\">Ver agenda ").append(escapar(agenda.idAgenda())).append("</a></td></tr>\n");
        }
        return html.append("</table>\n").toString();
    }

    /** Hora de inicio del primer hueco y de fin del último; vacío si la agenda no tiene huecos. */
    private static String horario(ResultadoAgenda agenda) {
        if (agenda.huecos().isEmpty()) {
            return "";
        }
        return agenda.huecos().get(0).inicio() + " - " + agenda.huecos().get(agenda.huecos().size() - 1).fin();
    }

    private static String error(RespuestaConsultaAgendas respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        return PaginaHtml.error(titulo, respuesta.mensaje())
                + "<p><a href=\"" + ConsultaAgendasHttp.RUTA_CONSULTA_AGENDAS + "\">Empezar una consulta nueva</a></p>\n";
    }
}

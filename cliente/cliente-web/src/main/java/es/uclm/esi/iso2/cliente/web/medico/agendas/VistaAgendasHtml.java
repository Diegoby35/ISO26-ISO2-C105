package es.uclm.esi.iso2.cliente.web.medico.agendas;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.util.Locale;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.agenda.EstadoHueco;
import es.uclm.esi.iso2.servidor.medico.agendas.HuecoAgenda;
import es.uclm.esi.iso2.servidor.medico.agendas.ResultadoAgenda;

/**
 * Vista del CU16: genera el HTML para abrir una agenda y el de su detalle con los huecos.
 * El listado de agendas con filtros es del CU17 (D-16), que enlazará con {@link AgendasHttp#RUTA_AGENDAS}.
 * Todo texto que viene de fuera se escapa antes de insertarlo en la página.
 */
public final class VistaAgendasHtml {

    private VistaAgendasHtml() {
    }

    /**
     * Formulario para abrir una agenda por su identificador.
     *
     * @param idMedico médico que consulta, para dejarlo rellenado
     * @param idAgenda agenda, para dejarla rellenada
     */
    public static String abrirAgenda(String idMedico, String idAgenda) {
        return cabecera("Gestionar agenda de realización")
                + "<form method=\"get\" action=\"" + AgendasHttp.RUTA_AGENDAS + "\">\n"
                + campo("idMedico", "Médico (identificador del SSO simulado)", idMedico)
                + campo("idAgenda", "Agenda", idAgenda)
                + "<button type=\"submit\">Abrir agenda</button>\n</form>\n" + pie();
    }

    /**
     * Detalle de una agenda con sus huecos. Si el médico es el responsable, cada hueco libre tiene un
     * botón para bloquearlo y cada hueco bloqueado uno para desbloquearlo.
     *
     * @param idMedico  médico que consulta
     * @param respuesta respuesta con la agenda, o con el error de la última operación
     * @param idAgenda  agenda a la que volver si hubo error
     */
    public static String detalle(String idMedico, RespuestaAgenda respuesta, String idAgenda) {
        if (!respuesta.esCorrecta()) {
            return cabecera("Agenda") + error(respuesta)
                    + "<p><a href=\"" + enlaceAgenda(idMedico, idAgenda) + "\">Volver a la agenda</a> · "
                    + "<a href=\"" + AgendasHttp.RUTA_AGENDAS + "\">Abrir otra agenda</a></p>\n" + pie();
        }
        ResultadoAgenda agenda = respuesta.agenda();
        StringBuilder html = new StringBuilder(cabecera("Agenda " + escapar(agenda.idAgenda())));
        html.append("<p>").append(agenda.fecha()).append(" · ").append(escapar(agenda.idSalaOEquipo()))
                .append(" · ").append(agenda.modalidad()).append(" · Responsable: ")
                .append(escapar(agenda.idMedicoResponsable())).append(" · Huecos libres: ")
                .append(agenda.huecosLibres()).append(" / ").append(agenda.huecos().size()).append("</p>\n");
        if (!agenda.gestionable()) {
            html.append("<p>Solo puede consultar esta agenda: la gestiona su médico responsable.</p>\n");
        }
        html.append("<table>\n<tr><th>Hueco</th><th>Estado</th><th>Motivo</th><th></th></tr>\n");
        for (HuecoAgenda hueco : agenda.huecos()) {
            html.append("<tr class=\"").append(hueco.estado().name().toLowerCase(Locale.ROOT)).append("\"><td>")
                    .append(hueco.inicio()).append(" - ").append(hueco.fin()).append("</td><td>")
                    .append(hueco.estado()).append("</td><td>").append(escapar(hueco.motivoBloqueo()))
                    .append("</td><td>").append(agenda.gestionable() ? accion(idMedico, agenda, hueco) : "")
                    .append("</td></tr>\n");
        }
        html.append("</table>\n<p><a href=\"").append(AgendasHttp.RUTA_AGENDAS).append("\">Abrir otra agenda</a></p>\n");
        return html.append(pie()).toString();
    }

    /** Enlace al detalle de una agenda. Es el que debe usar el CU17 desde su listado (D-16). */
    public static String enlaceAgenda(String idMedico, String idAgenda) {
        return AgendasHttp.RUTA_AGENDAS + "?idMedico=" + url(idMedico) + "&amp;idAgenda=" + url(idAgenda);
    }

    private static String accion(String idMedico, ResultadoAgenda agenda, HuecoAgenda hueco) {
        if (hueco.estado() == EstadoHueco.OCUPADO) {
            return "";
        }
        boolean bloquear = hueco.estado() == EstadoHueco.LIBRE;
        StringBuilder form = new StringBuilder("<form method=\"post\" action=\"")
                .append(bloquear ? AgendasHttp.RUTA_BLOQUEAR : AgendasHttp.RUTA_DESBLOQUEAR).append("\">")
                .append(oculto("idMedico", idMedico)).append(oculto("idAgenda", agenda.idAgenda()))
                .append(oculto("hora", hueco.inicio().toString()));
        if (bloquear) {
            form.append("<input name=\"motivo\" type=\"text\" placeholder=\"Motivo\" aria-label=\"Motivo del bloqueo\">");
        }
        return form.append("<button type=\"submit\">").append(bloquear ? "Bloquear" : "Desbloquear")
                .append("</button></form>").toString();
    }

    private static String error(RespuestaAgenda respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        return PaginaHtml.error(titulo, respuesta.mensaje());
    }
}

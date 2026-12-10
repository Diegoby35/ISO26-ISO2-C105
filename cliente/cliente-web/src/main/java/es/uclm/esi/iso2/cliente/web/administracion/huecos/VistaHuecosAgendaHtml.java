package es.uclm.esi.iso2.cliente.web.administracion.huecos;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.util.List;

import es.uclm.esi.iso2.cliente.web.administracion.huecos.RespuestaHuecosAgenda.TipoError;
import es.uclm.esi.iso2.servidor.administracion.huecos.EntradaEsperandoHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.HuecoDisponible;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Generador de HTML para la gestión de huecos en la agenda (CU30). Todo dato externo pasa por {@code escapar}.
 */
public final class VistaHuecosAgendaHtml {

    private static final String TITULO = "CU30 - Gestión de huecos disponibles en agenda";

    private VistaHuecosAgendaHtml() {
    }

    public static String enlaceHuecos(String idAdministrativo) {
        return HuecosAgendaHttp.RUTA_HUECOS + "?idAdministrativo=" + url(idAdministrativo);
    }

    /** Acceso inicial solicitando el identificador administrativo del SSO simulado. */
    public static String acceso() {
        return cabecera(TITULO)
                + "<form method=\"get\" action=\"" + HuecosAgendaHttp.RUTA_HUECOS + "\">\n"
                + campo("idAdministrativo", "Administrativo (identificador del SSO simulado)", "")
                + "<button type=\"submit\">Consultar huecos disponibles</button>\n</form>\n"
                + pie();
    }

    /** Pantalla principal con filtro de modalidad, huecos libres y asignación manual asistida. */
    public static String listado(String idAdmin, String filtroModalidad, RespuestaHuecosAgenda respuesta,
                                 String mensajeAviso, RespuestaHuecosAgenda errorAccion) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));

        if (!respuesta.esCorrecta()) {
            html.append(mensajeError(respuesta))
                    .append("<p><a href=\"").append(HuecosAgendaHttp.RUTA_HUECOS).append("\">Volver al acceso</a></p>\n")
                    .append(pie());
            return html.toString();
        }

        if (mensajeAviso != null && !mensajeAviso.isBlank()) {
            html.append(aviso(mensajeAviso));
        }
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(mensajeError(errorAccion));
        }

        html.append("<form method=\"get\" action=\"").append(HuecosAgendaHttp.RUTA_HUECOS).append("\">\n")
                .append(oculto("idAdministrativo", idAdmin)).append('\n')
                .append("<label for=\"modalidad\">Filtrar por modalidad</label>\n")
                .append("<select id=\"modalidad\" name=\"modalidad\">\n")
                .append(opcion("", "Todas", filtroModalidad));
        for (Modalidad m : Modalidad.values()) {
            html.append(opcion(m.name(), m.name(), filtroModalidad));
        }
        html.append("</select>\n<button type=\"submit\">Filtrar</button>\n</form>\n");

        List<EntradaEsperandoHueco> entradas = respuesta.consulta().entradasCompatibles();
        html.append("<h2>Huecos disponibles</h2>\n")
                .append(tablaHuecos(idAdmin, filtroModalidad, respuesta.consulta().huecos(), entradas))
                .append("<h2>Pacientes en lista de espera</h2>\n")
                .append(tablaEntradas(entradas))
                .append(pie());
        return html.toString();
    }

    private static String tablaHuecos(String idAdmin, String filtroModalidad,
                                      List<HuecoDisponible> huecos, List<EntradaEsperandoHueco> entradas) {
        if (huecos.isEmpty()) {
            return "<p>No hay huecos libres disponibles con los filtros indicados.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr>")
                .append("<th>Agenda</th><th>Sala / Equipo</th><th>Modalidad</th><th>Fecha</th>")
                .append("<th>Hora</th><th>Origen</th><th>Asignación manual</th>")
                .append("</tr></thead>\n<tbody>\n");
        int fila = 0;
        for (HuecoDisponible h : huecos) {
            fila++;
            List<EntradaEsperandoHueco> sugeridas = entradas.stream()
                    .filter(e -> e.modalidad() == h.modalidad())
                    .toList();
            html.append("<tr><td>").append(escapar(h.idAgenda()))
                    .append("</td><td>").append(escapar(h.idSalaOEquipo()))
                    .append("</td><td>").append(escapar(h.modalidad().name()))
                    .append("</td><td>").append(escapar(h.fecha().toString()))
                    .append("</td><td>").append(escapar(h.hora().toString()))
                    .append("</td><td>").append(h.liberadoPorCancelacion() ? "Liberado por cancelación" : "Disponible")
                    .append("</td><td>");
            if (sugeridas.isEmpty()) {
                html.append("Sin solicitudes compatibles en lista de espera");
            } else {
                String selectId = "entrada-" + fila;
                html.append("<form method=\"post\" action=\"").append(HuecosAgendaHttp.RUTA_ASIGNAR).append("\">")
                        .append(oculto("idAdministrativo", idAdmin))
                        .append(oculto("modalidad", filtroModalidad == null ? "" : filtroModalidad))
                        .append(oculto("idAgenda", h.idAgenda()))
                        .append(oculto("hora", h.hora().toString()))
                        .append("<label for=\"").append(selectId).append("\">Paciente sugerido</label>")
                        .append("<select id=\"").append(selectId).append("\" name=\"idEntrada\">");
                for (EntradaEsperandoHueco e : sugeridas) {
                    html.append("<option value=\"").append(escapar(e.idEntrada())).append("\">")
                            .append(escapar(e.prioridad().name() + " · " + e.idPaciente() + " (" + e.codigoTipoPrueba() + ")"))
                            .append("</option>");
                }
                html.append("</select><button type=\"submit\">Asignar hueco</button></form>");
            }
            html.append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String tablaEntradas(List<EntradaEsperandoHueco> entradas) {
        if (entradas.isEmpty()) {
            return "<p>No hay entradas activas en la lista de espera para esta modalidad.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr>")
                .append("<th>Entrada</th><th>Paciente</th><th>Solicitud</th><th>Prueba</th>")
                .append("<th>Modalidad</th><th>Prioridad</th><th>Observaciones</th>")
                .append("</tr></thead>\n<tbody>\n");
        for (EntradaEsperandoHueco e : entradas) {
            html.append("<tr><td>").append(escapar(e.idEntrada()))
                    .append("</td><td>").append(escapar(e.idPaciente()))
                    .append("</td><td>").append(escapar(e.idSolicitud()))
                    .append("</td><td>").append(escapar(e.codigoTipoPrueba()))
                    .append("</td><td>").append(escapar(e.modalidad() == null ? "-" : e.modalidad().name()))
                    .append("</td><td>").append(escapar(e.prioridad().name()))
                    .append("</td><td>").append(escapar(e.observaciones()))
                    .append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String mensajeError(RespuestaHuecosAgenda respuesta) {
        return error(tituloError(respuesta.error()), respuesta.mensajeError());
    }

    private static String tituloError(TipoError tipo) {
        return switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }

    private static String opcion(String valor, String etiqueta, String seleccionado) {
        boolean sel = seleccionado != null && valor.equalsIgnoreCase(seleccionado.strip());
        return "<option value=\"" + escapar(valor) + "\"" + (sel ? " selected" : "") + ">" + escapar(etiqueta) + "</option>\n";
    }
}

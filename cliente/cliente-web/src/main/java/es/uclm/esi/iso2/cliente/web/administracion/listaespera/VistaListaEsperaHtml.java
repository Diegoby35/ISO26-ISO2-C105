package es.uclm.esi.iso2.cliente.web.administracion.listaespera;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.util.List;

import es.uclm.esi.iso2.cliente.web.administracion.listaespera.RespuestaListaEspera.TipoError;
import es.uclm.esi.iso2.servidor.administracion.listaespera.ResultadoEntradaListaEspera;

/**
 * Generador de HTML para la gestión de la lista de espera (CU28). Todo dato externo pasa por {@code escapar}.
 */
public final class VistaListaEsperaHtml {

    private static final String TITULO_LISTADO = "CU28 - Lista de espera de pruebas diagnósticas";
    private static final String TITULO_ALTA = "CU28 - Añadir solicitud a la lista de espera";

    private VistaListaEsperaHtml() {
    }

    public static String enlaceListaEspera(String idAdministrativo) {
        return ListaEsperaHttp.RUTA_LISTA_ESPERA + "?idAdministrativo=" + url(idAdministrativo);
    }

    public static String enlaceAlta(String idAdministrativo) {
        return ListaEsperaHttp.RUTA_ALTA + "?idAdministrativo=" + url(idAdministrativo);
    }

    /** Acceso inicial solicitando el identificador administrativo del SSO simulado. */
    public static String acceso() {
        return cabecera(TITULO_LISTADO)
                + "<form method=\"get\" action=\"" + ListaEsperaHttp.RUTA_LISTA_ESPERA + "\">\n"
                + campo("idAdministrativo", "Administrativo (identificador del SSO simulado)", "")
                + "<button type=\"submit\">Consultar lista de espera</button>\n</form>\n"
                + pie();
    }

    /** Pantalla principal de consulta ordenada y filtrada con opción de alta y retirada. */
    public static String listado(String idAdmin, String filtroPaciente, String filtroPrueba, String filtroPrioridad,
                                 RespuestaListaEspera respuesta, String mensajeAviso, RespuestaListaEspera errorAccion) {
        StringBuilder html = new StringBuilder(cabecera(TITULO_LISTADO));

        if (!respuesta.esCorrecta()) {
            html.append(mensajeError(respuesta))
                    .append("<p><a href=\"").append(ListaEsperaHttp.RUTA_LISTA_ESPERA).append("\">Volver al acceso</a></p>\n")
                    .append(pie());
            return html.toString();
        }

        if (mensajeAviso != null && !mensajeAviso.isBlank()) {
            html.append(aviso(mensajeAviso));
        }
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(mensajeError(errorAccion));
        }

        html.append("<p><a href=\"").append(enlaceAlta(idAdmin)).append("\">Añadir solicitud a la lista de espera</a></p>\n")
                .append("<form method=\"get\" action=\"").append(ListaEsperaHttp.RUTA_LISTA_ESPERA).append("\">\n")
                .append(oculto("idAdministrativo", idAdmin)).append('\n')
                .append(campo("idPaciente", "Filtrar por paciente / SIP", filtroPaciente))
                .append(campo("codigoTipoPrueba", "Filtrar por tipo de prueba", filtroPrueba))
                .append("<label for=\"prioridad\">Filtrar por prioridad</label>\n")
                .append("<select id=\"prioridad\" name=\"prioridad\">\n")
                .append(opcion("", "Todas", filtroPrioridad))
                .append(opcion("URGENTE", "Urgente", filtroPrioridad))
                .append(opcion("PREFERENTE", "Preferente", filtroPrioridad))
                .append(opcion("ORDINARIA", "Ordinaria", filtroPrioridad))
                .append("</select>\n")
                .append("<button type=\"submit\">Filtrar</button>\n</form>\n");

        html.append(tabla(idAdmin, respuesta.lista().entradas())).append(pie());
        return html.toString();
    }

    /** Formulario de alta en la lista de espera, conservando los campos si hubo error. */
    public static String alta(String idAdmin, FormularioListaEspera form, RespuestaListaEspera rechazo) {
        StringBuilder html = new StringBuilder(cabecera(TITULO_ALTA));
        if (rechazo != null && !rechazo.esCorrecta()) {
            html.append(mensajeError(rechazo));
        }
        html.append("<form method=\"post\" action=\"").append(ListaEsperaHttp.RUTA_ALTA).append("\">\n")
                .append(campo("idAdministrativo", "Administrativo (identificador del SSO simulado)", idAdmin))
                .append(campo("idPaciente", "Identificador / SIP del paciente", form.idPaciente()))
                .append(campo("idSolicitud", "Identificador de la solicitud", form.idSolicitud()))
                .append("<label for=\"prioridad\">Prioridad</label>\n")
                .append("<select id=\"prioridad\" name=\"prioridad\">\n")
                .append(opcion("URGENTE", "Urgente", form.prioridad()))
                .append(opcion("PREFERENTE", "Preferente", form.prioridad()))
                .append(opcion("ORDINARIA", "Ordinaria", form.prioridad()))
                .append("</select>\n")
                .append(campo("observaciones", "Observaciones (opcional)", form.observaciones()))
                .append("<button type=\"submit\">Incluir en lista de espera</button>\n</form>\n")
                .append("<p><a href=\"").append(enlaceListaEspera(idAdmin)).append("\">Volver a la lista de espera</a></p>\n")
                .append(pie());
        return html.toString();
    }

    private static String tabla(String idAdmin, List<ResultadoEntradaListaEspera> entradas) {
        if (entradas.isEmpty()) {
            return "<p>No hay solicitudes en la lista de espera con los filtros indicados.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr>")
                .append("<th>ID</th><th>Paciente</th><th>Solicitud</th><th>Prueba</th>")
                .append("<th>Prioridad</th><th>Inclusión</th><th>Observaciones</th><th>Acciones</th>")
                .append("</tr></thead>\n<tbody>\n");
        for (ResultadoEntradaListaEspera e : entradas) {
            html.append("<tr><td>").append(escapar(e.idEntrada()))
                    .append("</td><td>").append(escapar(e.idPaciente()))
                    .append("</td><td>").append(escapar(e.idSolicitud()))
                    .append("</td><td>").append(escapar(e.codigoTipoPrueba()))
                    .append("</td><td>").append(escapar(e.prioridad().name()))
                    .append("</td><td>").append(escapar(e.fechaInclusion().toString()))
                    .append("</td><td>").append(escapar(e.observaciones()))
                    .append("</td><td>");
            if (e.retirable()) {
                String idEsc = escapar(e.idEntrada());
                html.append("<form method=\"post\" action=\"").append(ListaEsperaHttp.RUTA_PRIORIDAD).append("\">")
                        .append(oculto("idAdministrativo", idAdmin))
                        .append(oculto("idEntrada", e.idEntrada()))
                        .append("<label for=\"prioridad-").append(idEsc).append("\">Prioridad</label>")
                        .append("<select id=\"prioridad-").append(idEsc).append("\" name=\"prioridad\">")
                        .append(opcion("URGENTE", "Urgente", e.prioridad().name()))
                        .append(opcion("PREFERENTE", "Preferente", e.prioridad().name()))
                        .append(opcion("ORDINARIA", "Ordinaria", e.prioridad().name()))
                        .append("</select>")
                        .append("<label for=\"motivo-").append(idEsc).append("\">Motivo</label>")
                        .append("<input id=\"motivo-").append(idEsc).append("\" name=\"motivo\" type=\"text\" value=\"\" placeholder=\"Motivo (opcional)\">")
                        .append("<button type=\"submit\">Cambiar prioridad</button></form>")
                        .append("<form method=\"post\" action=\"").append(ListaEsperaHttp.RUTA_RETIRAR).append("\">")
                        .append(oculto("idAdministrativo", idAdmin))
                        .append(oculto("idEntrada", e.idEntrada()))
                        .append("<button type=\"submit\">Retirar</button></form>");
            }
            html.append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String mensajeError(RespuestaListaEspera respuesta) {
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
        return "<option value=\"" + valor + "\"" + (sel ? " selected" : "") + ">" + etiqueta + "</option>\n";
    }
}

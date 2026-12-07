package es.uclm.esi.iso2.cliente.web.administrador.actividad;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.format.DateTimeFormatter;

import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.actividad.ResultadoActividad;

/**
 * Vista del CU34: formulario de filtros (usuario, fechas y tipo de evento) y tabla con los eventos del
 * sistema. Es solo de lectura: no hay ningún botón para cambiar o borrar registros. Todo texto que viene
 * de fuera se escapa.
 */
public final class VistaActividadHtml {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private VistaActividadHtml() {
    }

    /**
     * Página de la auditoría del sistema: el formulario con lo que escribió el administrador y, si ya se
     * consultó, el resultado o el error.
     *
     * @param respuesta resultado de la consulta, o null si todavía no se ha consultado
     */
    public static String busqueda(String idAdministrador, String idUsuario, String desde, String hasta, String tipo,
                                  RespuestaActividad respuesta) {
        StringBuilder html = new StringBuilder(cabecera("Auditoría de actividades del sistema"))
                .append("<p>Acciones administrativas y eventos de sesión de todos los usuarios. ")
                .append("Los registros son de solo lectura: no se pueden modificar ni borrar.</p>\n")
                .append("<form method=\"get\" action=\"").append(ActividadHttp.RUTA_ACTIVIDAD).append("\">\n")
                .append(campo("idAdministrador", "Administrador (identificador del SSO simulado)", idAdministrador))
                .append(campo("idUsuario", "Usuario (opcional)", idUsuario))
                .append(campo("desde", "Desde (opcional)", "date", desde))
                .append(campo("hasta", "Hasta (opcional)", "date", hasta))
                .append(selectorTipo(tipo))
                .append("<button type=\"submit\">Consultar eventos</button>\n</form>\n");
        if (respuesta != null) {
            html.append(respuesta.esCorrecta() ? tabla(respuesta.resultado()) : error(titulo(respuesta), respuesta.mensaje()));
        }
        return html.append(pie()).toString();
    }

    /** Enlace a la auditoría del sistema de un administrador, para el menú de inicio u otro caso de uso. */
    public static String enlaceActividad(String idAdministrador) {
        return ActividadHttp.RUTA_ACTIVIDAD + "?idAdministrador=" + url(idAdministrador);
    }

    /** Desplegable con "Todos" y cada tipo de evento, con el elegido marcado. */
    private static String selectorTipo(String tipo) {
        StringBuilder html = new StringBuilder("<label for=\"tipo\">Tipo de evento (opcional)</label>\n")
                .append("<select id=\"tipo\" name=\"tipo\">\n")
                .append(opcion("", "Todos", tipo == null || tipo.isBlank()));
        for (TipoEventoSistema t : TipoEventoSistema.values()) {
            html.append(opcion(t.name(), t.descripcion(), t.name().equals(tipo)));
        }
        return html.append("</select>\n").toString();
    }

    private static String opcion(String valor, String etiqueta, boolean elegida) {
        return "<option value=\"" + valor + "\"" + (elegida ? " selected" : "") + ">" + escapar(etiqueta)
                + "</option>\n";
    }

    private static String tabla(ResultadoActividad resultado) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Eventos del sistema</h2>\n");
        if (resultado.eventos().isEmpty()) {
            return html.append("<p>No hay eventos registrados con esos criterios.</p>\n</section>\n").toString();
        }
        html.append("<p>").append(resultado.eventos().size()).append(" eventos, de ellos ")
                .append(resultado.eventosDenegados()).append(" denegados y ")
                .append(resultado.eventosFallidos()).append(" fallidos.</p>\n")
                .append("<table>\n<tr><th>Fecha y hora</th><th>Usuario</th><th>Categoría</th><th>Evento</th>")
                .append("<th>Caso de uso</th><th>Detalle</th><th>Resultado</th></tr>\n");
        for (EventoSistema evento : resultado.eventos()) {
            html.append("<tr><td>").append(evento.fechaHora().format(FECHA_HORA))
                    .append("</td><td>").append(escapar(evento.idUsuario()))
                    .append("</td><td>").append(evento.categoria())
                    .append("</td><td>").append(escapar(evento.tipo().descripcion()))
                    .append("</td><td>").append(escapar(evento.casoDeUso()))
                    .append("</td><td>").append(escapar(evento.detalle().isEmpty() ? "-" : evento.detalle()))
                    .append("</td><td>").append(resultado(evento.resultado()))
                    .append("</td></tr>\n");
        }
        return html.append("</table>\n</section>\n").toString();
    }

    /** Los eventos denegados y fallidos se destacan, porque son las posibles anomalías. */
    private static String resultado(ResultadoEvento resultado) {
        return resultado == ResultadoEvento.CORRECTO
                ? resultado.name() : "<strong class=\"error\">" + resultado.name() + "</strong>";
    }

    private static String titulo(RespuestaActividad respuesta) {
        return switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }
}

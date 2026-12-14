package es.uclm.esi.iso2.cliente.web.administrador.estadisticas;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.CitasPorEstado;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.SolicitudesPorEstado;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.TendenciaMensual;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.UsoTipoPrueba;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.UsuariosPorRol;

/** Presentación accesible de los indicadores agregados del CU37; no calcula ni identifica datos personales. */
public final class VistaEstadisticasGlobalesHtml {

    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es"));

    private VistaEstadisticasGlobalesHtml() {
    }

    public static String enlaceEstadisticas(String idAdministrador) {
        return EstadisticasGlobalesHttp.RUTA_ESTADISTICAS + "?idAdministrador=" + url(idAdministrador);
    }

    public static String pagina(String idAdministrador, RespuestaEstadisticasGlobales respuesta) {
        StringBuilder html = new StringBuilder(cabecera("Estadísticas globales del servicio"))
                .append("<p>Indicadores agregados del hospital. La tendencia y el uso por tipo abarcan los últimos ")
                .append("doce meses; los recuentos por estado incluyen el histórico disponible.</p>\n")
                .append("<form method=\"get\" action=\"").append(EstadisticasGlobalesHttp.RUTA_ESTADISTICAS)
                .append("\">\n")
                .append(campo("idAdministrador", "Administrador (identificador del SSO simulado)",
                        idAdministrador))
                .append("<button type=\"submit\">Consultar estadísticas</button>\n</form>\n");
        if (respuesta != null) {
            html.append(respuesta.esCorrecta()
                    ? resultado(respuesta.resultado())
                    : error(titulo(respuesta), respuesta.mensaje())
                            + "<p><a href=\"" + EstadisticasGlobalesHttp.RUTA_ESTADISTICAS
                            + "\">Volver a consultar</a></p>\n");
        }
        return html.append(pie()).toString();
    }

    private static String resultado(ResultadoEstadisticasGlobales resultado) {
        StringBuilder html = new StringBuilder("<p>Actualizado el ")
                .append(resultado.generadoEn()).append(".</p>\n")
                .append("<section>\n<h2>Usuarios por rol</h2>\n<table>\n")
                .append("<tr><th>Rol</th><th>Usuarios</th><th>Distribución</th></tr>\n");
        for (UsuariosPorRol usuario : resultado.usuariosPorRol()) {
            html.append("<tr><th scope=\"row\">").append(escapar(usuario.rol().name()))
                    .append("</th><td>").append(usuario.cantidad()).append("</td><td>")
                    .append(barra("Usuarios " + usuario.rol(), usuario.porcentajeGrafico(), usuario.cantidad()))
                    .append("</td></tr>\n");
        }
        html.append("</table>\n</section>\n<section>\n<h2>Solicitudes por estado</h2>\n<table>\n")
                .append("<tr><th>Estado</th><th>Total</th></tr>\n");
        for (SolicitudesPorEstado solicitud : resultado.solicitudesPorEstado()) {
            html.append("<tr><th scope=\"row\">").append(escapar(solicitud.estado().name()))
                    .append("</th><td>").append(solicitud.cantidad()).append("</td></tr>\n");
        }
        html.append("</table>\n</section>\n<section>\n<h2>Citas por estado</h2>\n<table>\n")
                .append("<tr><th>Estado</th><th>Total</th></tr>\n");
        for (CitasPorEstado cita : resultado.citasPorEstado()) {
            html.append("<tr><th scope=\"row\">").append(escapar(cita.estado().name()))
                    .append("</th><td>").append(cita.cantidad()).append("</td></tr>\n");
        }
        html.append("</table>\n</section>\n<section>\n<h2>Tendencia mensual</h2>\n")
                .append("<table>\n<tr><th>Mes</th><th>Solicitudes</th><th>Citas</th></tr>\n");
        for (TendenciaMensual mes : resultado.tendenciaMensual()) {
            html.append("<tr><th scope=\"row\">").append(escapar(MES.format(mes.mes())))
                    .append("</th><td>").append(barra("Solicitudes", mes.porcentajeSolicitudes(),
                            mes.solicitudes()))
                    .append("</td><td>").append(barra("Citas", mes.porcentajeCitas(), mes.citas()))
                    .append("</td></tr>\n");
        }
        html.append("</table>\n</section>\n<section>\n<h2>Solicitudes por tipo de prueba</h2>\n<table>\n")
                .append("<tr><th>Tipo</th><th>Modalidad</th><th>Solicitudes</th><th>Distribución</th></tr>\n");
        if (resultado.usoPorTipo().isEmpty()) {
            html.append("<tr><td colspan=\"4\">No hay solicitudes en el periodo.</td></tr>\n");
        }
        for (UsoTipoPrueba tipo : resultado.usoPorTipo()) {
            html.append("<tr><th scope=\"row\">").append(escapar(tipo.nombre()))
                    .append(" (").append(escapar(tipo.codigo())).append(")</th><td>")
                    .append(tipo.modalidad() == null ? "No disponible" : escapar(tipo.modalidad().name()))
                    .append("</td><td>").append(tipo.solicitudes()).append("</td><td>")
                    .append(barra("Solicitudes de " + tipo.nombre(), tipo.porcentajeGrafico(), tipo.solicitudes()))
                    .append("</td></tr>\n");
        }
        return html.append("</table>\n</section>\n").toString();
    }

    private static String barra(String etiqueta, int porcentaje, int cantidad) {
        return "<label>" + escapar(etiqueta) + ": <progress max=\"100\" value=\"" + porcentaje + "\">"
                + porcentaje + "%</progress> " + cantidad + "</label>";
    }

    private static String titulo(RespuestaEstadisticasGlobales respuesta) {
        return switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }
}

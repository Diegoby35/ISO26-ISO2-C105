package es.uclm.esi.iso2.cliente.web.administrador.reportes;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.format.DateTimeFormatter;

import es.uclm.esi.iso2.cliente.web.administrador.reportes.ReportesUsoControlador.Periodo;
import es.uclm.esi.iso2.cliente.web.administrador.reportes.ReportesUsoHttp.FiltrosFormulario;
import es.uclm.esi.iso2.cliente.web.administrador.reportes.RespuestaReportesUso.TipoError;
import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.Resumen;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorCasoDeUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorDia;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorTipoUsuario;

/**
 * HTML del CU38 - Reportes de uso. Todo dato externo pasa por {@code escapar}. Solo muestra datos agregados que
 * trae el reporte del servidor, sin identificadores de usuarios ni de pacientes (D-05, D-55).
 */
public final class VistaReportesUsoHtml {

    static final String TITULO = "CU38 - Reportes de uso del sistema";
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DIA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaReportesUsoHtml() {
    }

    /** Enlace a la página con el administrador ya rellenado, para el menú. */
    public static String enlaceReportes(String idAdministrador) {
        return ReportesUsoHttp.RUTA_REPORTES + "?idAdministrador=" + url(idAdministrador);
    }

    /** Solo el formulario. */
    public static String formulario(FiltrosFormulario filtros) {
        return cabecera(TITULO) + introduccion() + formularioFiltros(filtros) + pie();
    }

    /** Formulario y reporte (con los enlaces de descarga), o formulario y error. */
    public static String reporte(FiltrosFormulario filtros, RespuestaReportesUso respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            return html.append(error(tituloError(respuesta.error()), respuesta.mensajeError()))
                    .append(formularioFiltros(filtros)).append(pie()).toString();
        }
        ReporteUso r = respuesta.reporte();
        html.append(formularioFiltros(filtros))
                .append("<p>Periodo del ").append(r.desde().format(DIA)).append(" al ").append(r.hasta().format(DIA))
                .append(" (").append(r.dias()).append(" días) · Tipo de usuario: ")
                .append(escapar(r.tipoUsuario() == null ? "todos" : etiqueta(r.tipoUsuario())))
                .append(" · Generado el ").append(r.generadoEn().format(DIA_HORA)).append("</p>\n")
                .append("<p>Descargar: <a href=\"").append(enlaceDescarga(filtros, "csv"))
                .append("\">CSV (hoja de cálculo)</a> · <a href=\"").append(enlaceDescarga(filtros, "pdf"))
                .append("\">PDF (para presentar)</a></p>\n")
                .append(resumen(r.resumen()))
                .append(porTipoUsuario(r))
                .append(porCasoDeUso(r))
                .append(porDia(r))
                .append("<p>Datos agregados de los registros de actividad (CU34) y de accesos a datos clínicos (CU35). ")
                .append("No incluye identificadores de usuarios ni de pacientes.</p>\n")
                .append(pie());
        return html.toString();
    }

    static String enlaceDescarga(FiltrosFormulario f, String formato) {
        return ReportesUsoHttp.RUTA_DESCARGAR + "?idAdministrador=" + url(f.idAdministrador())
                + "&amp;periodo=" + url(f.periodo()) + "&amp;desde=" + url(f.desde()) + "&amp;hasta=" + url(f.hasta())
                + "&amp;tipoUsuario=" + url(f.tipoUsuario()) + "&amp;formato=" + url(formato);
    }

    private static String introduccion() {
        return "<p>Reporte histórico del uso de la plataforma en un periodo ya terminado (como muy tarde, ayer). "
                + "La actividad de hoy se consulta en la auditoría del sistema (CU34).</p>\n";
    }

    private static String formularioFiltros(FiltrosFormulario f) {
        Periodo elegido = f.periodo() == null || f.periodo().isBlank() ? Periodo.MES_ANTERIOR : Periodo.desde(f.periodo());
        StringBuilder html = new StringBuilder("<form method=\"get\" action=\"")
                .append(ReportesUsoHttp.RUTA_REPORTES).append("\">\n")
                .append(campo("idAdministrador", "Administrador (identificador del SSO simulado)", f.idAdministrador()))
                .append("<label for=\"periodo\">Periodo</label>\n<select id=\"periodo\" name=\"periodo\">\n");
        for (Periodo p : Periodo.values()) {
            html.append(opcion(p.valor(), p.etiqueta(), p == elegido));
        }
        html.append("</select>\n")
                .append(campo("desde", "Desde (solo para el periodo personalizado)", "date", f.desde()))
                .append(campo("hasta", "Hasta, incluido (solo para el periodo personalizado)", "date", f.hasta()))
                .append("<label for=\"tipoUsuario\">Tipo de usuario</label>\n")
                .append("<select id=\"tipoUsuario\" name=\"tipoUsuario\">\n")
                .append(opcion("", "Todos", f.tipoUsuario() == null || f.tipoUsuario().isBlank()));
        for (Rol rol : Rol.values()) {
            html.append(opcion(rol.name(), etiqueta(rol), rol.name().equals(f.tipoUsuario())));
        }
        return html.append("</select>\n<button type=\"submit\">Ver reporte</button>\n</form>\n").toString();
    }

    private static String opcion(String valor, String etiqueta, boolean elegida) {
        return "<option value=\"" + escapar(valor) + "\"" + (elegida ? " selected" : "") + ">" + escapar(etiqueta)
                + "</option>\n";
    }

    static String etiqueta(Rol rol) {
        return switch (rol) {
            case PACIENTE -> "Pacientes";
            case MEDICO -> "Médicos";
            case ADMINISTRATIVO -> "Personal administrativo";
            case ADMINISTRADOR -> "Administradores del sistema";
        };
    }

    private static String etiquetaTipo(String tipo) {
        for (Rol rol : Rol.values()) {
            if (rol.name().equals(tipo)) {
                return etiqueta(rol);
            }
        }
        return tipo;
    }

    private static String resumen(Resumen s) {
        return "<section>\n<h2>Resumen</h2>\n<table>\n<tbody>\n"
                + fila("Usuarios activos", s.usuariosActivos())
                + fila("Inicios de sesión", s.iniciosSesion())
                + fila("Inicios de sesión rechazados", s.iniciosSesionRechazados())
                + fila("Acciones de administración", s.accionesAdministracion())
                + fila("Accesos a datos clínicos", s.accesosClinicos())
                + fila("Operaciones denegadas", s.operacionesDenegadas())
                + "</tbody>\n</table>\n</section>\n";
    }

    private static String fila(String indicador, int valor) {
        return "<tr><th scope=\"row\">" + indicador + "</th><td>" + valor + "</td></tr>\n";
    }

    private static String porTipoUsuario(ReporteUso r) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Uso por tipo de usuario</h2>\n<table>\n<thead><tr>"
                + "<th scope=\"col\">Tipo de usuario</th><th scope=\"col\">Usuarios activos</th>"
                + "<th scope=\"col\">Inicios de sesión</th><th scope=\"col\">Operaciones</th>"
                + "<th scope=\"col\">Denegadas</th></tr></thead>\n<tbody>\n");
        for (UsoPorTipoUsuario u : r.porTipoUsuario()) {
            html.append("<tr><td>").append(escapar(etiquetaTipo(u.tipoUsuario()))).append("</td><td>")
                    .append(u.usuariosActivos()).append("</td><td>").append(u.iniciosSesion()).append("</td><td>")
                    .append(u.operaciones()).append("</td><td>").append(u.operacionesDenegadas()).append("</td></tr>\n");
        }
        return html.append("</tbody>\n</table>\n</section>\n").toString();
    }

    private static String porCasoDeUso(ReporteUso r) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Uso por caso de uso</h2>\n");
        if (r.porCasoDeUso().isEmpty()) {
            return html.append("<p>No hay operaciones en el periodo.</p>\n</section>\n").toString();
        }
        html.append("<table>\n<thead><tr><th scope=\"col\">Caso de uso</th><th scope=\"col\">Operaciones</th>"
                + "<th scope=\"col\">Denegadas</th></tr></thead>\n<tbody>\n");
        for (UsoPorCasoDeUso u : r.porCasoDeUso()) {
            html.append("<tr><td>").append(escapar(u.casoDeUso())).append("</td><td>").append(u.operaciones())
                    .append("</td><td>").append(u.operacionesDenegadas()).append("</td></tr>\n");
        }
        return html.append("</tbody>\n</table>\n</section>\n").toString();
    }

    private static String porDia(ReporteUso r) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Actividad por día</h2>\n");
        if (r.porDia().isEmpty()) {
            return html.append("<p>No hay actividad en el periodo.</p>\n</section>\n").toString();
        }
        html.append("<table>\n<thead><tr><th scope=\"col\">Día</th><th scope=\"col\">Inicios de sesión</th>"
                + "<th scope=\"col\">Operaciones</th></tr></thead>\n<tbody>\n");
        for (UsoPorDia d : r.porDia()) {
            html.append("<tr><td>").append(d.fecha().format(DIA)).append("</td><td>").append(d.iniciosSesion())
                    .append("</td><td>").append(d.operaciones()).append("</td></tr>\n");
        }
        return html.append("</tbody>\n</table>\n</section>\n").toString();
    }

    private static String tituloError(TipoError tipo) {
        return tipo == TipoError.PERMISOS ? "Sin permiso" : "Datos no válidos";
    }
}

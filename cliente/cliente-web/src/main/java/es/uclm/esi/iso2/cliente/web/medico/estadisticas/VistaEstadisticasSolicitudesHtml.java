package es.uclm.esi.iso2.cliente.web.medico.estadisticas;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import es.uclm.esi.iso2.cliente.web.medico.estadisticas.EstadisticasSolicitudesHttp.FiltrosFormulario;
import es.uclm.esi.iso2.cliente.web.medico.estadisticas.RespuestaEstadisticasSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.EsperaPorPrioridad;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.UsoTipoPrueba;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * HTML del CU22 - Estadísticas de solicitudes del médico. Todo dato externo pasa por {@code escapar}. Solo
 * muestra lo que traen las estadísticas del servidor, que no tienen datos de pacientes ni clínicos (D-51).
 */
public final class VistaEstadisticasSolicitudesHtml {

    static final String TITULO = "CU22 - Estadísticas de mis solicitudes";
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DIA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaEstadisticasSolicitudesHtml() {
    }

    /** Enlace a la página con el médico ya rellenado, para el menú. */
    public static String enlaceEstadisticas(String idMedico) {
        return EstadisticasSolicitudesHttp.RUTA_ESTADISTICAS + "?idMedico=" + url(idMedico);
    }

    /** Solo el formulario de filtros. */
    public static String formulario(FiltrosFormulario filtros, List<TipoPrueba> tipos) {
        return cabecera(TITULO) + formularioFiltros(filtros, tipos) + pie();
    }

    /** Formulario, estadísticas o error, y enlace para exportarlas. */
    public static String estadisticas(FiltrosFormulario filtros, List<TipoPrueba> tipos,
                                      RespuestaEstadisticasSolicitudes respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            return html.append(error(tituloError(respuesta.error()), respuesta.mensajeError()))
                    .append(formularioFiltros(filtros, tipos)).append(pie()).toString();
        }
        ResultadoEstadisticasSolicitudes e = respuesta.estadisticas();
        html.append(formularioFiltros(filtros, tipos))
                .append("<p>Solicitudes pedidas del ").append(e.desde().format(DIA)).append(" al ")
                .append(e.hasta().format(DIA)).append(" · Tipo de prueba: ")
                .append(escapar(e.codigoTipoPrueba() == null ? "todos" : e.codigoTipoPrueba()))
                .append(" · Prioridad: ").append(e.prioridad() == null ? "todas" : nombre(e.prioridad()))
                .append(" · Calculadas el ").append(e.generadoEn().format(DIA_HORA)).append("</p>\n")
                .append("<p><a href=\"").append(enlaceExportar(filtros)).append("\">Exportar a CSV</a></p>\n")
                .append(resumen(e))
                .append(esperas(e))
                .append(usoRecursos(e))
                .append(adherencia(e))
                .append("<p>Estas estadísticas solo cuentan sus propias solicitudes y no muestran pacientes ni "
                        + "información clínica.</p>\n")
                .append(pie());
        return html.toString();
    }

    static String enlaceExportar(FiltrosFormulario filtros) {
        return EstadisticasSolicitudesHttp.RUTA_EXPORTAR + "?idMedico=" + url(filtros.idMedico())
                + "&amp;desde=" + url(filtros.desde()) + "&amp;hasta=" + url(filtros.hasta())
                + "&amp;codigoTipoPrueba=" + url(filtros.codigoTipoPrueba())
                + "&amp;prioridad=" + url(filtros.prioridad());
    }

    private static String formularioFiltros(FiltrosFormulario f, List<TipoPrueba> tipos) {
        StringBuilder html = new StringBuilder("<form method=\"get\" action=\"")
                .append(EstadisticasSolicitudesHttp.RUTA_ESTADISTICAS).append("\">\n")
                .append(campo("idMedico", "Médico (identificador del SSO simulado)", f.idMedico()))
                .append(campo("desde", "Desde (fecha de la solicitud)", "date", f.desde()))
                .append(campo("hasta", "Hasta (incluido)", "date", f.hasta()))
                .append("<label for=\"codigoTipoPrueba\">Tipo de prueba</label>\n")
                .append("<select id=\"codigoTipoPrueba\" name=\"codigoTipoPrueba\">\n")
                .append(opcion("", "Todos", f.codigoTipoPrueba()));
        for (TipoPrueba tipo : tipos) {
            html.append(opcion(tipo.codigo(), tipo.nombre() + " (" + tipo.codigo() + ")", f.codigoTipoPrueba()));
        }
        html.append("</select>\n<label for=\"prioridad\">Prioridad</label>\n")
                .append("<select id=\"prioridad\" name=\"prioridad\">\n")
                .append(opcion("", "Todas", f.prioridad()));
        for (Prioridad prioridad : Prioridad.values()) {
            html.append(opcion(prioridad.name(), nombre(prioridad), f.prioridad()));
        }
        return html.append("</select>\n<button type=\"submit\">Ver estadísticas</button>\n</form>\n").toString();
    }

    private static String opcion(String valor, String texto, String elegido) {
        boolean marcada = valor.isEmpty() ? elegido == null || elegido.isBlank() : valor.equals(elegido);
        return "<option value=\"" + escapar(valor) + "\"" + (marcada ? " selected" : "") + ">" + escapar(texto)
                + "</option>\n";
    }

    private static String resumen(ResultadoEstadisticasSolicitudes e) {
        var s = e.solicitudes();
        return "<h2>Mis solicitudes por estado</h2>\n<table>\n<thead><tr><th>Pendientes</th><th>Citadas</th>"
                + "<th>Realizadas</th><th>Informadas</th><th>Canceladas</th><th>Total</th></tr></thead>\n"
                + "<tbody><tr><td>" + s.pendientes() + "</td><td>" + s.citadas() + "</td><td>" + s.realizadas()
                + "</td><td>" + s.informadas() + "</td><td>" + s.canceladas() + "</td><td>" + s.total()
                + "</td></tr></tbody></table>\n";
    }

    private static String esperas(ResultadoEstadisticasSolicitudes e) {
        StringBuilder html = new StringBuilder("<h2>Tiempos de espera por prioridad (días)</h2>\n")
                .append("<table>\n<thead><tr><th>Prioridad</th><th>Solicitudes</th><th>Citadas</th>"
                        + "<th>Media hasta la cita</th><th>Realizadas</th><th>Media hasta la realización</th>"
                        + "<th>Sin citar</th><th>Media sin citar</th><th>Máxima sin citar</th></tr></thead>\n<tbody>\n");
        for (EsperaPorPrioridad p : e.esperas()) {
            html.append("<tr><td>").append(nombre(p.prioridad())).append("</td><td>").append(p.solicitudes())
                    .append("</td><td>").append(p.citadas()).append("</td><td>").append(decimal(p.diasMediosHastaCita()))
                    .append("</td><td>").append(p.realizadas()).append("</td><td>")
                    .append(decimal(p.diasMediosHastaRealizacion())).append("</td><td>").append(p.sinCitar())
                    .append("</td><td>").append(decimal(p.diasMediosSinCitar())).append("</td><td>")
                    .append(p.diasMaximosSinCitar()).append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String usoRecursos(ResultadoEstadisticasSolicitudes e) {
        StringBuilder html = new StringBuilder("<h2>Uso de recursos por tipo de prueba</h2>\n");
        if (e.usoRecursos().isEmpty()) {
            return html.append("<p>No ha pedido pruebas en el periodo.</p>\n").toString();
        }
        html.append("<table>\n<thead><tr><th>Tipo de prueba</th><th>Modalidad</th><th>Solicitadas</th>"
                + "<th>Realizadas</th><th>Canceladas</th></tr></thead>\n<tbody>\n");
        for (UsoTipoPrueba u : e.usoRecursos()) {
            html.append("<tr><td>").append(escapar(u.nombre())).append(" (").append(escapar(u.codigoTipoPrueba()))
                    .append(")</td><td>").append(u.modalidad() == null ? "—" : escapar(u.modalidad().name()))
                    .append("</td><td>").append(u.solicitadas()).append("</td><td>").append(u.realizadas())
                    .append("</td><td>").append(u.canceladas()).append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String adherencia(ResultadoEstadisticasSolicitudes e) {
        var a = e.adherencia();
        return "<h2>Adherencia al seguimiento</h2>\n<ul>\n"
                + "<li>Prescripciones de seguimiento activas: " + a.prescripcionesActivas() + "</li>\n"
                + "<li>Revisiones previstas vencidas en el periodo: " + a.revisionesVencidas() + " · cumplidas: "
                + a.revisionesCumplidas() + " · sin cumplir: " + a.revisionesSinCumplir() + "</li>\n"
                + "<li>Adherencia: " + decimal(a.porcentajeAdherencia()) + " %</li>\n</ul>\n"
                + "<p>Una revisión está cumplida si el paciente tiene una prueba realizada del mismo tipo entre su "
                + "fecha prevista y la de la revisión siguiente.</p>\n";
    }

    static String nombre(Prioridad prioridad) {
        return switch (prioridad) {
            case URGENTE -> "Urgente";
            case PREFERENTE -> "Preferente";
            case ORDINARIA -> "Ordinaria";
        };
    }

    private static String decimal(double valor) {
        return String.format(Locale.forLanguageTag("es-ES"), "%.1f", valor);
    }

    private static String tituloError(TipoError tipo) {
        return switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }
}

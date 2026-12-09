package es.uclm.esi.iso2.cliente.web.administracion.informes;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

import es.uclm.esi.iso2.cliente.web.administracion.informes.InformesOperativosHttp.FiltrosFormulario;
import es.uclm.esi.iso2.cliente.web.administracion.informes.RespuestaInformeOperativo.TipoError;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.CargaMedico;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.IncidenciaOperativa;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.OcupacionAgenda;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * HTML del CU31 - Informes operativos. Todo dato externo pasa por {@code escapar}. Solo muestra lo que trae el
 * informe del servidor, que ya no tiene datos de pacientes ni clínicos (CA4, D-46).
 */
public final class VistaInformesOperativosHtml {

    static final String TITULO = "CU31 - Informes operativos";
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DIA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaInformesOperativosHtml() {
    }

    /** Enlace a la página con el administrativo ya rellenado, para el menú. */
    public static String enlaceInformes(String idAdministrativo) {
        return InformesOperativosHttp.RUTA_INFORMES + "?idAdministrativo=" + url(idAdministrativo);
    }

    /** Solo el formulario de filtros. */
    public static String formulario(FiltrosFormulario filtros) {
        return cabecera(TITULO) + formularioFiltros(filtros) + pie();
    }

    /** Formulario, informe o error, y enlace para exportarlo. */
    public static String informe(FiltrosFormulario filtros, RespuestaInformeOperativo respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            return html.append(error(tituloError(respuesta.error()), respuesta.mensajeError()))
                    .append(formularioFiltros(filtros)).append(pie()).toString();
        }
        ResultadoInformeOperativo informe = respuesta.informe();
        html.append(formularioFiltros(filtros))
                .append("<p>Periodo del ").append(informe.desde().format(DIA)).append(" al ")
                .append(informe.hasta().format(DIA)).append(" · Médico: ")
                .append(escapar(informe.idMedico() == null ? "todos" : informe.idMedico()))
                .append(" · Tipo de prueba: ")
                .append(escapar(informe.codigoTipoPrueba() == null ? "todos" : informe.codigoTipoPrueba()))
                .append(" · Generado el ").append(informe.generadoEn().format(DIA_HORA)).append("</p>\n")
                .append("<p><a href=\"").append(enlaceExportar(filtros)).append("\">Exportar a CSV</a></p>\n")
                .append(citas(informe))
                .append(cargaMedicos(informe))
                .append(ocupacion(informe))
                .append(esperas(informe))
                .append(incidencias(informe))
                .append("<p>Este informe solo contiene datos operativos: no muestra pacientes ni información "
                        + "clínica de las pruebas.</p>\n")
                .append(pie());
        return html.toString();
    }

    static String enlaceExportar(FiltrosFormulario filtros) {
        return InformesOperativosHttp.RUTA_EXPORTAR + "?idAdministrativo=" + url(filtros.idAdministrativo())
                + "&amp;desde=" + url(filtros.desde()) + "&amp;hasta=" + url(filtros.hasta())
                + "&amp;idMedico=" + url(filtros.idMedico()) + "&amp;codigoTipoPrueba="
                + url(filtros.codigoTipoPrueba());
    }

    private static String formularioFiltros(FiltrosFormulario f) {
        return "<form method=\"get\" action=\"" + InformesOperativosHttp.RUTA_INFORMES + "\">\n"
                + campo("idAdministrativo", "Administrativo (identificador del SSO simulado)", f.idAdministrativo())
                + campo("desde", "Desde", "date", f.desde())
                + campo("hasta", "Hasta (incluido)", "date", f.hasta())
                + campo("idMedico", "Médico (opcional)", f.idMedico())
                + campo("codigoTipoPrueba", "Tipo de prueba (código del catálogo, opcional)", f.codigoTipoPrueba())
                + "<button type=\"submit\">Generar informe</button>\n</form>\n";
    }

    private static String citas(ResultadoInformeOperativo informe) {
        var c = informe.citas();
        var x = informe.cancelaciones();
        return "<h2>Citas atendidas y canceladas</h2>\n<table>\n<thead><tr><th>Pendientes</th><th>Atendidas</th>"
                + "<th>Canceladas</th><th>Total</th><th>% cancelación</th></tr></thead>\n<tbody><tr><td>"
                + c.pendientes() + "</td><td>" + c.atendidas() + "</td><td>" + c.canceladas() + "</td><td>" + c.total()
                + "</td><td>" + porcentaje(c.porcentajeCancelacion()) + "</td></tr></tbody></table>\n"
                + "<p>Canceladas por el paciente: " + x.porPaciente() + " · por el administrativo: "
                + x.porAdministrativo() + " · sin registro: " + x.sinRegistro() + "</p>\n";
    }

    private static String cargaMedicos(ResultadoInformeOperativo informe) {
        StringBuilder html = new StringBuilder("<h2>Carga de trabajo por médico</h2>\n");
        if (informe.cargaMedicos().isEmpty()) {
            return html.append("<p>No hay consultas ni pruebas realizadas en el periodo.</p>\n").toString();
        }
        html.append("<table>\n<thead><tr><th>Médico</th><th>Consultas pendientes</th><th>Consultas atendidas</th>"
                + "<th>Consultas canceladas</th><th>Pruebas realizadas</th><th>Carga</th></tr></thead>\n<tbody>\n");
        for (CargaMedico c : informe.cargaMedicos()) {
            html.append("<tr><td>").append(escapar(c.idMedico())).append("</td><td>").append(c.consultasPendientes())
                    .append("</td><td>").append(c.consultasAtendidas()).append("</td><td>")
                    .append(c.consultasCanceladas()).append("</td><td>").append(c.pruebasRealizadas())
                    .append("</td><td>").append(c.carga()).append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String ocupacion(ResultadoInformeOperativo informe) {
        StringBuilder html = new StringBuilder("<h2>Ocupación de las agendas de realización</h2>\n");
        if (informe.ocupacion().isEmpty()) {
            return html.append("<p>No hay agendas de realización en el periodo.</p>\n").toString();
        }
        html.append("<table>\n<thead><tr><th>Fecha</th><th>Sala o equipo</th><th>Modalidad</th><th>Responsable</th>"
                + "<th>Huecos</th><th>Bloqueados</th><th>Ocupados</th><th>Libres</th><th>% ocupación</th></tr>"
                + "</thead>\n<tbody>\n");
        for (OcupacionAgenda o : informe.ocupacion()) {
            html.append("<tr><td>").append(o.fecha().format(DIA)).append("</td><td>")
                    .append(escapar(o.idSalaOEquipo())).append("</td><td>").append(escapar(String.valueOf(o.modalidad())))
                    .append("</td><td>").append(escapar(o.idMedicoResponsable())).append("</td><td>").append(o.huecos())
                    .append("</td><td>").append(o.bloqueados()).append("</td><td>").append(o.ocupados())
                    .append("</td><td>").append(o.libres()).append("</td><td>")
                    .append(porcentaje(o.porcentajeOcupacion())).append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String esperas(ResultadoInformeOperativo informe) {
        var e = informe.esperas();
        Map<Prioridad, Integer> p = e.enListaPorPrioridad();
        return "<h2>Esperas (situación actual)</h2>\n<ul>\n"
                + "<li>En lista de espera: " + e.enListaDeEspera() + " (urgentes " + p.getOrDefault(Prioridad.URGENTE, 0)
                + ", preferentes " + p.getOrDefault(Prioridad.PREFERENTE, 0) + ", ordinarias "
                + p.getOrDefault(Prioridad.ORDINARIA, 0) + ")</li>\n"
                + "<li>Días medios en lista: " + decimal(e.diasMediosEnLista()) + " · espera más larga: "
                + e.diasMaximosEnLista() + " días</li>\n"
                + "<li>Solicitudes sin citar: " + e.solicitudesSinCitar() + " · días medios desde que se pidieron: "
                + decimal(e.diasMediosSinCitar()) + "</li>\n</ul>\n";
    }

    private static String incidencias(ResultadoInformeOperativo informe) {
        StringBuilder html = new StringBuilder("<h2>Incidencias de las pruebas</h2>\n");
        if (informe.incidencias().isEmpty()) {
            return html.append("<p>No hay incidencias en el periodo.</p>\n").toString();
        }
        html.append("<table>\n<thead><tr><th>Fecha</th><th>Sala o equipo</th><th>Tipo</th><th>Gravedad</th></tr>"
                + "</thead>\n<tbody>\n");
        for (IncidenciaOperativa i : informe.incidencias()) {
            html.append("<tr><td>").append(i.fechaRegistro().format(DIA_HORA)).append("</td><td>")
                    .append(escapar(i.idSalaOEquipo())).append("</td><td>").append(escapar(String.valueOf(i.tipo())))
                    .append("</td><td>").append(escapar(String.valueOf(i.gravedad()))).append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String porcentaje(double valor) {
        return decimal(valor) + " %";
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

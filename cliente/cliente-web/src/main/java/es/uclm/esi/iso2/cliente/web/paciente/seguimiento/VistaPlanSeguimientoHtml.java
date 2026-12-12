package es.uclm.esi.iso2.cliente.web.paciente.seguimiento;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import es.uclm.esi.iso2.cliente.web.paciente.historial.VistaHistorialPruebasHtml;
import es.uclm.esi.iso2.cliente.web.paciente.seguimiento.RespuestaPlanSeguimiento.TipoError;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.ResultadoPlanSeguimiento;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.ResultadoSeguimiento;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.RevisionPrevista;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

/**
 * HTML del CU10 - Acceso a información sobre pruebas de seguimiento y revisiones periódicas. Es el apartado del
 * plan de seguimiento dentro del historial clínico del paciente (enlazado desde el CU07). Todo dato externo pasa
 * por {@code escapar}, y solo se muestra lo que trae el resultado del servidor: las revisiones pendientes y sus
 * fechas las calcula el servidor (D-05, D-44).
 */
public final class VistaPlanSeguimientoHtml {

    static final String TITULO = "CU10 - Mi plan de seguimiento";
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private VistaPlanSeguimientoHtml() {
    }

    /** Enlace al plan de seguimiento de un paciente, para el menú o para otros casos de uso (CU07). */
    public static String enlacePlan(String idPaciente) {
        return PlanSeguimientoHttp.RUTA_PLAN_SEGUIMIENTO + "?idPaciente=" + url(idPaciente);
    }

    /** Formulario de acceso con el paciente (SSO simulado). */
    public static String acceso(String idPaciente) {
        return cabecera(TITULO) + formularioPaciente(idPaciente) + pie();
    }

    /** Pruebas de seguimiento del paciente con su objetivo, frecuencia, indicaciones y próximas revisiones. */
    public static String plan(String idPaciente, RespuestaPlanSeguimiento respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            return html.append(error(tituloError(respuesta.error()), respuesta.mensajeError()))
                    .append(formularioPaciente(idPaciente)).append(pie()).toString();
        }
        ResultadoPlanSeguimiento plan = respuesta.plan();
        html.append("<p>Paciente: <strong>").append(escapar(plan.idPaciente())).append("</strong></p>\n")
                .append("<p>Este apartado de su historial clínico recoge las pruebas que su médico le ha indicado "
                        + "repetir de forma periódica. Las fechas son estimadas: admisión le dará la cita con el día "
                        + "y la hora concretos.</p>\n");
        if (plan.seguimientos().isEmpty()) {
            html.append("<p>No tiene pruebas de seguimiento ni revisiones periódicas.</p>\n");
        }
        for (ResultadoSeguimiento seguimiento : plan.seguimientos()) {
            html.append(seguimiento(seguimiento));
        }
        return html.append("<p><a href=\"").append(VistaHistorialPruebasHtml.enlaceHistorial(plan.idPaciente()))
                .append("\">Ver mi historial de pruebas realizadas</a></p>\n")
                .append(pie()).toString();
    }

    private static String seguimiento(ResultadoSeguimiento s) {
        StringBuilder html = new StringBuilder("<section>\n<h2>").append(escapar(s.nombrePrueba()))
                .append(s.activo() ? "" : " (finalizado)").append("</h2>\n<dl>\n")
                .append(dato("Objetivo", objetivo(s.objetivo())));
        if (!s.explicacion().isBlank()) {
            html.append(dato("Explicación de su médico", s.explicacion()));
        }
        html.append(dato("Frecuencia", frecuencia(s.periodicidad())))
                .append(dato("Primera revisión", fecha(s.fechaInicio())))
                .append("<dt>Indicaciones</dt><dd>").append(indicaciones(s)).append("</dd>\n</dl>\n")
                .append("<h3>Próximas revisiones</h3>\n").append(revisiones(s))
                .append("</section>\n");
        return html.toString();
    }

    private static String indicaciones(ResultadoSeguimiento s) {
        if (s.indicaciones().isEmpty()) {
            return "No necesita preparación especial.";
        }
        StringBuilder html = new StringBuilder("<ul>");
        for (String indicacion : s.indicaciones()) {
            html.append("<li>").append(escapar(indicacion)).append("</li>");
        }
        return html.append("</ul>").toString();
    }

    private static String revisiones(ResultadoSeguimiento s) {
        if (!s.activo()) {
            return "<p>El seguimiento ha finalizado: no tiene más revisiones.</p>\n";
        }
        if (s.proximasRevisiones().isEmpty()) {
            return "<p>No le quedan revisiones pendientes de este seguimiento.</p>\n";
        }
        Integer total = s.periodicidad() == null ? null : s.periodicidad().numeroRevisiones();
        StringBuilder html = new StringBuilder(
                "<table>\n<thead><tr><th>Revisión</th><th>Fecha estimada</th></tr></thead>\n<tbody>\n");
        for (RevisionPrevista revision : s.proximasRevisiones()) {
            html.append("<tr><td>").append(revision.numero()).append(total == null ? "" : " de " + total)
                    .append("</td><td>").append(fecha(revision.fechaEstimada())).append("</td></tr>\n");
        }
        html.append("</tbody></table>\n");
        if (total == null) {
            html.append("<p>Este seguimiento no tiene fecha de fin: se muestran las próximas revisiones.</p>\n");
        }
        return html.toString();
    }

    /** Frecuencia legible, por ejemplo "Cada 6 meses, 4 revisiones en total". */
    static String frecuencia(Periodicidad periodicidad) {
        if (periodicidad == null) {
            return "No indicada";
        }
        boolean una = periodicidad.intervalo() == 1;
        String unidad = periodicidad.unidad() == UnidadPeriodicidad.SEMANAS
                ? (una ? "semana" : "semanas")
                : (una ? "mes" : "meses");
        String cada = una ? "Cada " + unidad : "Cada " + periodicidad.intervalo() + " " + unidad;
        if (periodicidad.esIndefinida()) {
            return cada + ", sin número de revisiones fijado";
        }
        return cada + ", " + periodicidad.numeroRevisiones()
                + (periodicidad.numeroRevisiones() == 1 ? " revisión en total" : " revisiones en total");
    }

    /** Objetivo del seguimiento en palabras del paciente. */
    static String objetivo(MotivoSeguimiento motivo) {
        if (motivo == null) {
            return "No indicado";
        }
        return switch (motivo) {
            case CONTROL_NODULOS -> "Control de nódulos";
            case REVISION_ONCOLOGICA -> "Revisión oncológica";
            case CRIBADO -> "Cribado (detección precoz)";
            case OTRO -> "Otro motivo (vea la explicación de su médico)";
        };
    }

    private static String formularioPaciente(String idPaciente) {
        return "<form method=\"get\" action=\"" + PlanSeguimientoHttp.RUTA_PLAN_SEGUIMIENTO + "\">\n"
                + campo("idPaciente", "Paciente (identificador del SSO simulado)", idPaciente)
                + "<button type=\"submit\">Ver mi plan de seguimiento</button>\n</form>\n";
    }

    private static String dato(String etiqueta, String valor) {
        return "<dt>" + etiqueta + "</dt><dd>" + escapar(valor) + "</dd>\n";
    }

    private static String fecha(LocalDate dia) {
        return dia == null ? "" : dia.format(FORMATO);
    }

    private static String tituloError(TipoError tipo) {
        return switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }
}

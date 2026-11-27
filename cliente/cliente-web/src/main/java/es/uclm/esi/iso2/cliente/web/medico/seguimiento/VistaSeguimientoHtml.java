package es.uclm.esi.iso2.cliente.web.medico.seguimiento;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campoConId;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.seguimiento.ResultadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

/**
 * Vista del CU12: consulta de las prescripciones de un paciente, formulario de prescripción y confirmación.
 * Solo muestra lo que trae el resultado del servidor y escapa todo texto que viene de fuera.
 */
public final class VistaSeguimientoHtml {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private VistaSeguimientoHtml() {
    }

    /** Enlace a la pantalla con las prescripciones de un paciente, para el menú y otros casos de uso. */
    public static String enlaceSeguimiento(String idMedico, String idPaciente) {
        return SeguimientoHttp.RUTA_SEGUIMIENTO + "?idMedico=" + url(idMedico) + "&amp;idPaciente=" + url(idPaciente);
    }

    /**
     * Página principal: consulta de prescripciones de un paciente y formulario para prescribir.
     *
     * @param tipos    tipos de prueba del catálogo
     * @param idMedico médico de la última petición, o null
     * @param anterior datos del formulario a conservar, o null
     * @param error    respuesta con el error del último envío, o null
     * @param listado  resultado de la consulta de un paciente, o null si no se ha consultado
     */
    public static String pagina(List<TipoPrueba> tipos, String idMedico, FormularioPrescripcion anterior,
                                RespuestaSeguimiento error, RespuestaSeguimiento listado) {
        FormularioPrescripcion datos = anterior != null ? anterior : FormularioPrescripcion.paraPaciente(null);
        StringBuilder html = new StringBuilder(cabecera("Prescripción de pruebas de seguimiento"));
        if (error != null && !error.esCorrecta()) {
            html.append(PaginaHtml.error(titulo(error), error.mensaje()));
        }
        html.append("<section>\n<h2>Prescripciones de un paciente</h2>\n")
                .append("<form method=\"get\" action=\"").append(SeguimientoHttp.RUTA_SEGUIMIENTO).append("\">\n")
                .append(campoConId("consultaMedico", "idMedico", "Médico (identificador del SSO simulado)", "text", idMedico))
                .append(campoConId("consultaPaciente", "idPaciente", "Paciente", "text", datos.idPaciente()))
                .append("<button type=\"submit\">Consultar prescripciones</button>\n</form>\n");
        if (listado != null) {
            html.append(listado(listado));
        }
        html.append("</section>\n<section>\n<h2>Nueva prescripción</h2>\n")
                .append(formulario(tipos, idMedico, datos))
                .append("</section>\n");
        return html.append(pie()).toString();
    }

    /** Confirmación de la prescripción registrada, con sus próximas revisiones previstas. */
    public static String confirmacion(ResultadoPrescripcion r, String idMedico) {
        StringBuilder html = new StringBuilder(cabecera("Prescripción de seguimiento registrada"))
                .append("<p>Identificador: <strong>").append(escapar(r.idPrescripcion())).append("</strong></p>\n")
                .append("<p>Estado: <strong>").append(r.estado()).append("</strong></p>\n<ul>\n")
                .append("<li>Paciente: ").append(escapar(r.idPaciente())).append("</li>\n")
                .append("<li>Prueba: ").append(escapar(r.nombreTipoPrueba())).append("</li>\n")
                .append("<li>Motivo: ").append(motivo(r.motivo())).append("</li>\n")
                .append("<li>Periodicidad: ").append(periodicidad(r.periodicidad())).append("</li>\n")
                .append("<li>Primera revisión: ").append(fecha(r.fechaInicio())).append("</li>\n");
        if (!r.observaciones().isEmpty()) {
            html.append("<li>Observaciones: ").append(escapar(r.observaciones())).append("</li>\n");
        }
        html.append("<li>Próximas revisiones previstas: ").append(fechas(r.proximasFechas())).append("</li>\n</ul>\n")
                .append("<p>Las citas de cada revisión las programa admisión.</p>\n")
                .append("<p><a href=\"").append(enlaceSeguimiento(idMedico, r.idPaciente()))
                .append("\">Ver las prescripciones del paciente</a></p>\n")
                .append("<p><a href=\"").append(SeguimientoHttp.RUTA_SEGUIMIENTO).append("\">Nueva prescripción</a></p>\n");
        return html.append(pie()).toString();
    }

    private static String listado(RespuestaSeguimiento listado) {
        if (!listado.esCorrecta()) {
            return PaginaHtml.error(titulo(listado), listado.mensaje());
        }
        if (listado.prescripciones().isEmpty()) {
            return "<p>El paciente no tiene prescripciones de seguimiento.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<tr><th>Identificador</th><th>Prueba</th><th>Motivo</th>"
                + "<th>Periodicidad</th><th>Primera revisión</th><th>Próximas revisiones</th><th>Estado</th>"
                + "<th>Médico responsable</th></tr>\n");
        for (ResultadoPrescripcion r : listado.prescripciones()) {
            html.append("<tr><td>").append(escapar(r.idPrescripcion()))
                    .append("</td><td>").append(escapar(r.nombreTipoPrueba()))
                    .append("</td><td>").append(motivo(r.motivo()))
                    .append("</td><td>").append(periodicidad(r.periodicidad()))
                    .append("</td><td>").append(fecha(r.fechaInicio()))
                    .append("</td><td>").append(fechas(r.proximasFechas()))
                    .append("</td><td>").append(r.estado())
                    .append("</td><td>").append(escapar(r.idMedicoPrescriptor()))
                    .append("</td></tr>\n");
        }
        return html.append("</table>\n").toString();
    }

    private static String formulario(List<TipoPrueba> tipos, String idMedico, FormularioPrescripcion datos) {
        StringBuilder html = new StringBuilder("<form method=\"post\" action=\"")
                .append(SeguimientoHttp.RUTA_SEGUIMIENTO).append("\">\n")
                .append(campoConId("idMedico", "idMedico", "Médico (identificador del SSO simulado)", "text", idMedico))
                .append(campoConId("idPaciente", "idPaciente", "Paciente", "text", datos.idPaciente()))
                .append("<label for=\"codigoTipoPrueba\">Prueba de seguimiento</label>\n")
                .append("<select id=\"codigoTipoPrueba\" name=\"codigoTipoPrueba\">\n");
        for (TipoPrueba tipo : tipos) {
            html.append("<option value=\"").append(escapar(tipo.codigo())).append('"')
                    .append(tipo.codigo().equals(datos.codigoTipoPrueba()) ? " selected" : "").append('>')
                    .append(escapar(tipo.nombre())).append(" (").append(tipo.modalidad()).append(")</option>\n");
        }
        html.append("</select>\n<label for=\"motivo\">Motivo</label>\n<select id=\"motivo\" name=\"motivo\">\n");
        for (MotivoSeguimiento motivo : MotivoSeguimiento.values()) {
            html.append("<option value=\"").append(motivo).append('"')
                    .append(motivo.name().equals(datos.motivo()) ? " selected" : "").append('>')
                    .append(motivo(motivo)).append("</option>\n");
        }
        html.append("</select>\n<label for=\"observaciones\">Observaciones (obligatorias si el motivo es Otro)</label>\n")
                .append("<textarea id=\"observaciones\" name=\"observaciones\">")
                .append(escapar(datos.observaciones())).append("</textarea>\n")
                .append(campoConId("intervalo", "intervalo", "Repetir cada", "number", datos.intervalo()))
                .append("<fieldset><legend>Unidad</legend>\n");
        for (UnidadPeriodicidad unidad : UnidadPeriodicidad.values()) {
            html.append("<label><input type=\"radio\" name=\"unidad\" value=\"").append(unidad).append('"')
                    .append(unidad.name().equals(datos.unidad()) ? " checked" : "").append("> ")
                    .append(unidad == UnidadPeriodicidad.SEMANAS ? "Semanas" : "Meses").append("</label>\n");
        }
        html.append("</fieldset>\n")
                .append(campoConId("numeroRevisiones", "numeroRevisiones",
                        "Número de revisiones (vacío si no tiene fin fijado)", "number", datos.numeroRevisiones()))
                .append(campoConId("fechaInicio", "fechaInicio", "Fecha de la primera revisión", "date", datos.fechaInicio()))
                .append("<button type=\"submit\">Prescribir seguimiento</button>\n</form>\n");
        return html.toString();
    }

    static String titulo(RespuestaSeguimiento respuesta) {
        return switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }

    static String motivo(MotivoSeguimiento motivo) {
        return switch (motivo) {
            case CONTROL_NODULOS -> "Control de nódulos";
            case REVISION_ONCOLOGICA -> "Revisión oncológica";
            case CRIBADO -> "Cribado";
            case OTRO -> "Otro";
        };
    }

    static String periodicidad(Periodicidad p) {
        boolean singular = p.intervalo() == 1;
        String unidad = p.unidad() == UnidadPeriodicidad.SEMANAS
                ? (singular ? "semana" : "semanas") : (singular ? "mes" : "meses");
        String total = p.esIndefinida() ? "sin fin fijado"
                : p.numeroRevisiones() + (p.numeroRevisiones() == 1 ? " revisión" : " revisiones");
        return "Cada " + p.intervalo() + " " + unidad + ", " + total;
    }

    private static String fecha(LocalDate fecha) {
        return FECHA.format(fecha);
    }

    private static String fechas(List<LocalDate> fechas) {
        return fechas.isEmpty() ? "Ninguna" : fechas.stream().map(VistaSeguimientoHtml::fecha)
                .collect(Collectors.joining(", "));
    }
}

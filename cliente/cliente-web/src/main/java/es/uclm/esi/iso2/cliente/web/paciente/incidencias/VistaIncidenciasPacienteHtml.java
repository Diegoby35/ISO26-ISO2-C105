package es.uclm.esi.iso2.cliente.web.paciente.incidencias;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import es.uclm.esi.iso2.cliente.web.paciente.incidencias.RespuestaIncidenciasPaciente.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.CitaIncidencia;
import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciasPaciente;

/**
 * Páginas HTML del CU08 - Comunicar incidencias (paciente). Todo dato que viene del usuario o del servidor se escapa.
 * Solo muestra lo que devuelve el servidor (D-17): no decide qué citas admiten incidencias.
 */
public final class VistaIncidenciasPacienteHtml {

    static final String TITULO = "CU08 - Comunicar una incidencia";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaIncidenciasPacienteHtml() {
    }

    /** Enlace a la página de incidencias de un paciente, para el menú o para otros casos de uso. */
    public static String enlaceIncidencias(String idPaciente) {
        return IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE + "?idPaciente=" + url(idPaciente);
    }

    /** Enlace al formulario con una cita ya elegida. */
    public static String enlaceComunicar(String idPaciente, String idCita) {
        return enlaceIncidencias(idPaciente) + "&idCita=" + url(idCita) + "#comunicar";
    }

    /** Formulario de acceso con el paciente (SSO simulado). */
    public static String acceso() {
        return cabecera(TITULO) + formularioPaciente() + pie();
    }

    /**
     * Página del paciente: el formulario para comunicar una incidencia, sus incidencias y sus citas, o el error que
     * impide verlas.
     *
     * @param formulario  lo que había escrito (o la cita elegida desde la tabla)
     * @param aviso       mensaje tras comunicar una incidencia, o null
     * @param errorAccion error al comunicarla, o null
     */
    public static String pagina(String idPaciente, RespuestaIncidenciasPaciente respuesta,
                                FormularioIncidenciaPaciente formulario, String aviso,
                                RespuestaIncidenciasPaciente errorAccion) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            html.append(mensajeError(respuesta));
            if (respuesta.error() == TipoError.PERMISOS) {
                return html.append("<p><a href=\"").append(IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE)
                        .append("\">Volver al acceso</a></p>\n").append(pie()).toString();
            }
            return html.append(formularioPaciente()).append(pie()).toString();
        }
        ResultadoIncidenciasPaciente consulta = respuesta.consulta();
        if (aviso != null && !aviso.isBlank()) {
            html.append(aviso(aviso));
        }
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(mensajeError(errorAccion));
        }
        return html.append("<p>Paciente: <strong>").append(escapar(consulta.idPaciente())).append("</strong></p>\n")
                .append(seccionFormulario(consulta, formulario))
                .append("<h2>Mis incidencias (").append(consulta.incidencias().size()).append(")</h2>\n")
                .append(tablaIncidencias(consulta.incidencias()))
                .append("<h2>Mis citas (").append(consulta.citas().size()).append(")</h2>\n")
                .append(tablaCitas(consulta))
                .append(pie()).toString();
    }

    private static String formularioPaciente() {
        return "<form method=\"get\" action=\"" + IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE + "\">\n"
                + campo("idPaciente", "Paciente (identificador del SSO simulado)", null)
                + "<button type=\"submit\">Ver mis incidencias</button>\n</form>\n";
    }

    private static String seccionFormulario(ResultadoIncidenciasPaciente consulta,
                                            FormularioIncidenciaPaciente formulario) {
        StringBuilder html = new StringBuilder("<section id=\"comunicar\">\n<h2>Comunicar una incidencia</h2>\n");
        if (consulta.citas().isEmpty()) {
            return html.append("<p>No tiene citas sobre las que comunicar una incidencia.</p>\n</section>\n")
                    .toString();
        }
        html.append("<p>Cuéntenos qué ha pasado con una de sus citas o pruebas. La incidencia llegará a Admisión, "
                        + "que la revisará y le responderá aquí.</p>\n")
                .append("<form method=\"post\" action=\"").append(IncidenciasPacienteHttp.RUTA_COMUNICAR).append("\">\n")
                .append(oculto("idPaciente", consulta.idPaciente())).append('\n')
                .append(oculto("claveEnvio", consulta.claveEnvio())).append('\n')
                .append("<label for=\"idCita\">Cita o prueba</label>\n<select id=\"idCita\" name=\"idCita\">\n")
                .append("<option value=\"\">Elija una cita</option>\n");
        for (CitaIncidencia cita : consulta.citas()) {
            html.append("<option value=\"").append(escapar(cita.idCita())).append('"')
                    .append(cita.idCita().equals(formulario.idCita()) ? " selected" : "").append('>')
                    .append(cita.fechaHora().format(FECHA_HORA)).append(" · ").append(tipoCita(cita.tipo()))
                    .append(" · ").append(escapar(cita.lugar())).append(" (").append(estadoCita(cita.estado()))
                    .append(")</option>\n");
        }
        html.append("</select>\n<label for=\"tipo\">Tipo de incidencia</label>\n<select id=\"tipo\" name=\"tipo\">\n")
                .append("<option value=\"\">Elija un tipo</option>\n");
        for (TipoIncidenciaPaciente tipo : TipoIncidenciaPaciente.values()) {
            html.append("<option value=\"").append(tipo.name()).append('"')
                    .append(tipo.name().equals(formulario.tipo()) ? " selected" : "").append('>')
                    .append(tipo.etiqueta()).append("</option>\n");
        }
        return html.append("</select>\n<label for=\"descripcion\">Qué ha pasado</label>\n")
                .append("<textarea id=\"descripcion\" name=\"descripcion\" rows=\"4\">")
                .append(escapar(formulario.descripcion())).append("</textarea>\n")
                .append("<button type=\"submit\">Enviar la incidencia</button>\n</form>\n</section>\n").toString();
    }

    private static String tablaIncidencias(List<ResultadoIncidenciaPaciente> incidencias) {
        if (incidencias.isEmpty()) {
            return "<p>No ha comunicado ninguna incidencia.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Comunicada el</th><th>Cita del</th>"
                + "<th>Tipo</th><th>Qué pasó</th><th>Estado</th><th>Respuesta de Admisión</th></tr></thead>\n"
                + "<tbody>\n");
        for (ResultadoIncidenciaPaciente incidencia : incidencias) {
            html.append("<tr><td>").append(fecha(incidencia.comunicadaEn()))
                    .append("</td><td>").append(incidencia.fechaHoraCita() == null ? "Cita no disponible"
                            : fecha(incidencia.fechaHoraCita()))
                    .append("</td><td>").append(incidencia.tipo().etiqueta())
                    .append("</td><td>").append(escapar(incidencia.descripcion()))
                    .append("</td><td>").append(incidencia.estado().etiqueta())
                    .append("</td><td>").append(incidencia.respuesta() == null ? "Pendiente de revisar"
                            : escapar(incidencia.respuesta()) + " (" + fecha(incidencia.cerradaEn()) + ")")
                    .append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String tablaCitas(ResultadoIncidenciasPaciente consulta) {
        if (consulta.citas().isEmpty()) {
            return "<p>No tiene citas.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Fecha y hora</th><th>Tipo</th><th>Lugar</th>"
                + "<th>Estado</th><th>Incidencia</th></tr></thead>\n<tbody>\n");
        for (CitaIncidencia cita : consulta.citas()) {
            html.append("<tr><td>").append(fecha(cita.fechaHora()))
                    .append("</td><td>").append(tipoCita(cita.tipo()))
                    .append("</td><td>").append(escapar(cita.lugar()))
                    .append("</td><td>").append(estadoCita(cita.estado()))
                    .append("</td><td><a href=\"").append(escapar(enlaceComunicar(consulta.idPaciente(), cita.idCita())))
                    .append("\">Comunicar una incidencia</a></td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String tipoCita(TipoCita tipo) {
        return tipo == TipoCita.PRUEBA_DIAGNOSTICA ? "Prueba diagnóstica" : "Consulta";
    }

    private static String estadoCita(EstadoCita estado) {
        return switch (estado) {
            case PROGRAMADA -> "Programada";
            case REPROGRAMADA -> "Reprogramada";
            case REALIZADA -> "Realizada";
            case CANCELADA -> "Cancelada";
        };
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora.format(FECHA_HORA);
    }

    private static String mensajeError(RespuestaIncidenciasPaciente respuesta) {
        return error(tituloError(respuesta.error()), respuesta.mensajeError());
    }

    private static String tituloError(TipoError tipo) {
        return switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }
}

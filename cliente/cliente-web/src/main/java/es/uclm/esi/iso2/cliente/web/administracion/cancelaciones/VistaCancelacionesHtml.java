package es.uclm.esi.iso2.cliente.web.administracion.cancelaciones;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campoConId;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import es.uclm.esi.iso2.cliente.web.administracion.cancelaciones.RespuestaCancelaciones.TipoError;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCancelacion;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCitaCancelable;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCitasPaciente;

/**
 * HTML del CU26 - Cancelación de una cita. Todo dato externo pasa por {@code escapar}. Solo muestra datos de
 * planificación de las citas, sin información clínica (D-05).
 */
public final class VistaCancelacionesHtml {

    static final String TITULO = "CU26 - Cancelar una cita";
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaCancelacionesHtml() {
    }

    /** Enlace a las citas de un paciente, para el menú o para otros casos de uso. */
    public static String enlaceCancelaciones(String idAdministrativo, String idPaciente) {
        return CancelacionesHttp.RUTA_CANCELACIONES + "?idAdministrativo=" + url(idAdministrativo)
                + "&amp;idPaciente=" + url(idPaciente);
    }

    /** Formulario de acceso: administrativo (SSO simulado) y paciente cuyas citas se quieren ver. */
    public static String acceso(String idAdministrativo, String idPaciente) {
        return cabecera(TITULO)
                + formularioPaciente(idAdministrativo, idPaciente, "Ver citas del paciente")
                + pie();
    }

    /**
     * Citas cancelables del paciente con un formulario de cancelación por cita y el historial de cancelaciones.
     *
     * @param aviso        confirmación tras cancelar, o null
     * @param errorAccion  error al cancelar, o null
     * @param idCitaError  cita en la que falló la cancelación, para conservar el motivo escrito
     * @param motivoError  motivo que había escrito el usuario
     */
    public static String citas(String idAdministrativo, RespuestaCancelaciones respuesta, String aviso,
                               RespuestaCancelaciones errorAccion, String idCitaError, String motivoError) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            return html.append(mensajeError(respuesta))
                    .append("<p><a href=\"").append(CancelacionesHttp.RUTA_CANCELACIONES)
                    .append("\">Volver al acceso</a></p>\n").append(pie()).toString();
        }
        ResultadoCitasPaciente citas = respuesta.citas();
        if (aviso != null && !aviso.isBlank()) {
            html.append(aviso(aviso));
        }
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(mensajeError(errorAccion));
        }
        html.append(formularioPaciente(idAdministrativo, citas.idPaciente(), "Cambiar de paciente"))
                .append("<h2>Citas que se pueden cancelar de ").append(escapar(citas.idPaciente())).append("</h2>\n")
                .append("<p>Solo aparecen las citas programadas o reprogramadas que aún no han tenido lugar. "
                        + "La cita no se borra: queda como cancelada y su hueco se libera.</p>\n")
                .append(tablaCancelables(idAdministrativo, citas, idCitaError, motivoError))
                .append("<h2>Cancelaciones del paciente</h2>\n")
                .append(tablaCancelaciones(citas.cancelaciones()))
                .append(pie());
        return html.toString();
    }

    private static String formularioPaciente(String idAdministrativo, String idPaciente, String boton) {
        return "<form method=\"get\" action=\"" + CancelacionesHttp.RUTA_CANCELACIONES + "\">\n"
                + campo("idAdministrativo", "Administrativo (identificador del SSO simulado)", idAdministrativo)
                + campo("idPaciente", "Paciente", idPaciente)
                + "<button type=\"submit\">" + boton + "</button>\n</form>\n";
    }

    private static String tablaCancelables(String idAdministrativo, ResultadoCitasPaciente citas,
                                           String idCitaError, String motivoError) {
        List<ResultadoCitaCancelable> cancelables = citas.cancelables();
        if (cancelables.isEmpty()) {
            return "<p>El paciente no tiene citas pendientes que se puedan cancelar.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Cita</th><th>Fecha y hora</th><th>Tipo</th>"
                + "<th>Médico</th><th>Sala o equipo</th><th>Estado</th><th>Cancelar</th></tr></thead>\n<tbody>\n");
        int fila = 0;
        for (ResultadoCitaCancelable cita : cancelables) {
            fila++;
            String motivo = cita.idCita().equals(idCitaError) ? motivoError : "";
            html.append("<tr><td>").append(escapar(cita.idCita()))
                    .append("</td><td>").append(fecha(cita.fechaHora()))
                    .append("</td><td>").append(escapar(cita.tipo().name()))
                    .append("</td><td>").append(escapar(cita.idDoctor()))
                    .append("</td><td>").append(escapar(cita.idSalaOEquipo()))
                    .append("</td><td>").append(escapar(cita.estado().name()))
                    .append("</td><td><form method=\"post\" action=\"").append(CancelacionesHttp.RUTA_CANCELAR).append("\">")
                    .append(oculto("idAdministrativo", idAdministrativo))
                    .append(oculto("idPaciente", citas.idPaciente()))
                    .append(oculto("idCita", cita.idCita())).append('\n')
                    .append(campoConId("motivo-" + fila, "motivo", "Motivo", "text", motivo))
                    .append("<button type=\"submit\">Cancelar cita</button></form></td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String tablaCancelaciones(List<ResultadoCancelacion> cancelaciones) {
        if (cancelaciones.isEmpty()) {
            return "<p>El paciente no tiene citas canceladas.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Cita</th><th>Fecha de la cita</th>"
                + "<th>Cancelada el</th><th>Por</th><th>Motivo</th></tr></thead>\n<tbody>\n");
        for (ResultadoCancelacion c : cancelaciones) {
            html.append("<tr><td>").append(escapar(c.idCita()))
                    .append("</td><td>").append(fecha(c.fechaHoraCita()))
                    .append("</td><td>").append(fecha(c.fechaHoraCancelacion()))
                    .append("</td><td>").append(escapar(c.idUsuario())).append(" (")
                    .append(c.origen().name().toLowerCase(java.util.Locale.ROOT)).append(")")
                    .append("</td><td>").append(escapar(c.motivo()))
                    .append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FORMATO);
    }

    private static String mensajeError(RespuestaCancelaciones respuesta) {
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

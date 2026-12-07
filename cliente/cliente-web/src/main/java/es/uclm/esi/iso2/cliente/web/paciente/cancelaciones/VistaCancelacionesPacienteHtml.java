package es.uclm.esi.iso2.cliente.web.paciente.cancelaciones;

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

import es.uclm.esi.iso2.cliente.web.paciente.cancelaciones.RespuestaCancelacionesPaciente.TipoError;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoAgendaPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoCitaPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoSolicitudCancelacion;

/**
 * HTML del CU04 - Solicitud de cancelación de citas programadas. Todo dato externo pasa por {@code escapar}.
 * Solo muestra lo que trae el resultado del servidor: datos de planificación de las citas, sin información
 * clínica, y el motivo solo de las cancelaciones que pidió el propio paciente (D-05, D-39).
 */
public final class VistaCancelacionesPacienteHtml {

    static final String TITULO = "CU04 - Cancelar una cita";
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaCancelacionesPacienteHtml() {
    }

    /** Enlace a la agenda de un paciente, para el menú o para otros casos de uso. */
    public static String enlaceCancelarCitas(String idPaciente) {
        return CancelacionesPacienteHttp.RUTA_CANCELAR_CITAS + "?idPaciente=" + url(idPaciente);
    }

    /** Formulario de acceso con el paciente (SSO simulado). */
    public static String acceso(String idPaciente) {
        return cabecera(TITULO) + formularioPaciente(idPaciente) + pie();
    }

    /**
     * Citas pendientes con un formulario de cancelación por cita y las citas ya canceladas.
     *
     * @param aviso        confirmación tras cancelar, o null
     * @param errorAccion  error al cancelar, o null
     * @param idCitaError  cita en la que falló la cancelación, para conservar el motivo escrito
     * @param motivoError  motivo que había escrito el paciente
     */
    public static String agenda(String idPaciente, RespuestaCancelacionesPaciente respuesta, String aviso,
                                RespuestaCancelacionesPaciente errorAccion, String idCitaError, String motivoError) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            return html.append(mensajeError(respuesta)).append(formularioPaciente(idPaciente)).append(pie())
                    .toString();
        }
        ResultadoAgendaPaciente agenda = respuesta.agenda();
        if (aviso != null && !aviso.isBlank()) {
            html.append(aviso(aviso));
        }
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(mensajeError(errorAccion));
        }
        html.append("<p>Paciente: <strong>").append(escapar(agenda.idPaciente())).append("</strong></p>\n")
                .append("<h2>Mis citas pendientes</h2>\n")
                .append("<p>Para cancelar una cita, escriba el motivo y pulse «Cancelar cita». La cancelación se "
                        + "aplica en el momento y no se puede deshacer: si la necesita otra vez, tendrá que pedir "
                        + "una cita nueva.</p>\n")
                .append(tablaPendientes(agenda, idCitaError, motivoError))
                .append("<h2>Citas canceladas</h2>\n")
                .append(tablaCanceladas(agenda.canceladas()))
                .append(pie());
        return html.toString();
    }

    private static String formularioPaciente(String idPaciente) {
        return "<form method=\"get\" action=\"" + CancelacionesPacienteHttp.RUTA_CANCELAR_CITAS + "\">\n"
                + campo("idPaciente", "Paciente (identificador del SSO simulado)", idPaciente)
                + "<button type=\"submit\">Ver mis citas</button>\n</form>\n";
    }

    private static String tablaPendientes(ResultadoAgendaPaciente agenda, String idCitaError, String motivoError) {
        List<ResultadoCitaPaciente> pendientes = agenda.pendientes();
        if (pendientes.isEmpty()) {
            return "<p>No tiene citas pendientes.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Fecha y hora</th><th>Tipo</th>"
                + "<th>Médico o sala</th><th>Estado</th><th>Cancelar</th></tr></thead>\n<tbody>\n");
        int fila = 0;
        for (ResultadoCitaPaciente cita : pendientes) {
            fila++;
            String motivo = cita.idCita().equals(idCitaError) ? motivoError : "";
            String lugar = cita.idDoctor() != null ? cita.idDoctor() : cita.idSalaOEquipo();
            html.append("<tr><td>").append(fecha(cita.fechaHora()))
                    .append("</td><td>").append(tipo(cita.tipo()))
                    .append("</td><td>").append(escapar(lugar))
                    .append("</td><td>").append(escapar(cita.estado().name().toLowerCase(java.util.Locale.ROOT)))
                    .append("</td><td><form method=\"post\" action=\"")
                    .append(CancelacionesPacienteHttp.RUTA_SOLICITAR).append("\">")
                    .append(oculto("idPaciente", agenda.idPaciente()))
                    .append(oculto("idCita", cita.idCita())).append('\n')
                    .append(campoConId("motivo-" + fila, "motivo", "Motivo", "text", motivo))
                    .append("<button type=\"submit\">Cancelar cita</button></form></td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String tablaCanceladas(List<ResultadoSolicitudCancelacion> canceladas) {
        if (canceladas.isEmpty()) {
            return "<p>No tiene citas canceladas.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Cita del</th><th>Cancelada el</th>"
                + "<th>Por</th><th>Motivo</th><th>Solicitud</th></tr></thead>\n<tbody>\n");
        for (ResultadoSolicitudCancelacion c : canceladas) {
            html.append("<tr><td>").append(fecha(c.fechaHoraCita()))
                    .append("</td><td>").append(fecha(c.fechaHoraCancelacion()))
                    .append("</td><td>").append(c.origen() == OrigenCancelacion.PACIENTE ? "Usted" : "El centro")
                    .append("</td><td>").append(escapar(c.motivo() == null ? "-" : c.motivo()))
                    .append("</td><td>Finalizada</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String tipo(TipoCita tipo) {
        return tipo == TipoCita.PRUEBA_DIAGNOSTICA ? "Prueba diagnóstica" : "Consulta";
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FORMATO);
    }

    private static String mensajeError(RespuestaCancelacionesPaciente respuesta) {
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

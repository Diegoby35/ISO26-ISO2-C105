package es.uclm.esi.iso2.cliente.web.paciente.cambios;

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
import java.util.Optional;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.cliente.web.paciente.cambios.RespuestaCambiosCitas.TipoError;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.cambios.CitaCambiable;
import es.uclm.esi.iso2.servidor.paciente.cambios.FranjaHoraria;
import es.uclm.esi.iso2.servidor.paciente.cambios.ResultadoAgendaCambios;
import es.uclm.esi.iso2.servidor.paciente.cambios.ResultadoSolicitudCambio;

/**
 * HTML del CU03 - Solicitud de cambio de citas programadas. La agenda muestra las citas pendientes con un enlace
 * para pedir el cambio de cada una (CA1); el formulario recoge el motivo y hasta tres opciones preferidas, día y
 * franja (CA2); y la tabla de solicitudes muestra cada petición con su estado (CA3). Todo dato externo pasa por
 * {@code escapar}. Solo muestra lo que envía el servidor: datos de planificación, sin información clínica (D-05).
 */
public final class VistaCambiosCitasHtml {

    static final String TITULO = "CU03 - Pedir el cambio de una cita";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaCambiosCitasHtml() {
    }

    /** Enlace a la agenda de cambios de un paciente, para el menú o para otros casos de uso. */
    public static String enlaceCambiarCitas(String idPaciente) {
        return CambiosCitasHttp.RUTA_CAMBIAR_CITAS + "?idPaciente=" + url(idPaciente);
    }

    /** Enlace al formulario para pedir el cambio de una cita concreta. */
    public static String enlacePedirCambio(String idPaciente, String idCita) {
        return enlaceCambiarCitas(idPaciente) + "&idCita=" + url(idCita);
    }

    /** Formulario de acceso con el paciente (SSO simulado). */
    public static String acceso() {
        return cabecera(TITULO) + formularioPaciente() + pie();
    }

    /**
     * Agenda del paciente, el formulario de cambio si ha elegido una cita y sus solicitudes, o el error que impide
     * verla.
     *
     * @param formulario  cita elegida y lo que había escrito, o null si no ha elegido ninguna
     * @param aviso       mensaje tras registrar la solicitud, o null
     * @param errorAccion error al registrarla, o null
     */
    public static String agenda(String idPaciente, RespuestaCambiosCitas respuesta, FormularioCambio formulario,
                                String aviso, RespuestaCambiosCitas errorAccion) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            html.append(mensajeError(respuesta));
            if (respuesta.error() == TipoError.PERMISOS) {
                return html.append("<p><a href=\"").append(CambiosCitasHttp.RUTA_CAMBIAR_CITAS)
                        .append("\">Volver al acceso</a></p>\n").append(pie()).toString();
            }
            return html.append(formularioPaciente()).append(pie()).toString();
        }
        ResultadoAgendaCambios agenda = respuesta.agenda();
        if (aviso != null && !aviso.isBlank()) {
            html.append(aviso(aviso));
        }
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(mensajeError(errorAccion));
        }
        html.append("<p>Paciente: <strong>").append(escapar(agenda.idPaciente())).append("</strong></p>\n");
        if (formulario != null) {
            html.append(seccionFormulario(agenda, formulario));
        }
        return html.append("<h2>Mis citas pendientes (").append(agenda.citas().size()).append(")</h2>\n")
                .append("<p>Pedir un cambio no cambia la cita: Admisión revisará su petición y, si puede, le dará "
                        + "una nueva. Mientras tanto, su cita sigue como está.</p>\n")
                .append(tablaCitas(agenda))
                .append("<h2>Mis solicitudes de cambio (").append(agenda.solicitudes().size()).append(")</h2>\n")
                .append(tablaSolicitudes(agenda.solicitudes()))
                .append(pie()).toString();
    }

    private static String formularioPaciente() {
        return "<form method=\"get\" action=\"" + CambiosCitasHttp.RUTA_CAMBIAR_CITAS + "\">\n"
                + campo("idPaciente", "Paciente (identificador del SSO simulado)", null)
                + "<button type=\"submit\">Ver mis citas</button>\n</form>\n";
    }

    private static String seccionFormulario(ResultadoAgendaCambios agenda, FormularioCambio formulario) {
        Optional<CitaCambiable> elegida = agenda.citas().stream()
                .filter(cita -> cita.idCita().equals(formulario.idCita()))
                .findFirst();
        if (elegida.isEmpty() || elegida.get().solicitudPendiente()) {
            return "<p>La cita elegida no está entre las que puede cambiar ahora. Elija otra en la tabla.</p>\n";
        }
        CitaCambiable cita = elegida.get();
        StringBuilder html = new StringBuilder("<section>\n<h2>Pedir el cambio de la cita del ")
                .append(cita.fechaHora().format(FECHA_HORA)).append("</h2>\n")
                .append("<p>").append(tipo(cita.tipo())).append(" en ").append(escapar(cita.lugar())).append(".</p>\n")
                .append("<form method=\"post\" action=\"").append(CambiosCitasHttp.RUTA_SOLICITAR).append("\">\n")
                .append(oculto("idPaciente", agenda.idPaciente())).append('\n')
                .append(oculto("idCita", cita.idCita())).append('\n')
                .append(campo("motivo", "Motivo del cambio", formulario.motivo()))
                .append("<p>Indique hasta tres opciones que le vendrían bien, de la que más a la que menos. "
                        + "La primera es obligatoria.</p>\n");
        for (int i = 1; i <= FormularioCambio.OPCIONES; i++) {
            html.append("<fieldset><legend>Opción ").append(i).append("</legend>\n")
                    .append(campoConId("fecha" + i, "fecha" + i, "Día", "date", formulario.fechas().get(i - 1)))
                    .append(desplegableFranja(i, formulario.franjas().get(i - 1)))
                    .append("</fieldset>\n");
        }
        return html.append("<button type=\"submit\">Enviar la solicitud de cambio</button>\n</form>\n")
                .append("<p><a href=\"").append(enlaceCambiarCitas(agenda.idPaciente()))
                .append("\">No pedir el cambio</a></p>\n</section>\n").toString();
    }

    private static String desplegableFranja(int fila, String elegida) {
        String id = "franja" + fila;
        StringBuilder html = new StringBuilder("<label for=\"").append(id).append("\">Franja</label>\n<select id=\"")
                .append(id).append("\" name=\"").append(id).append("\">\n<option value=\"\">Elija una franja</option>\n");
        for (FranjaHoraria franja : FranjaHoraria.values()) {
            html.append("<option value=\"").append(franja.name()).append('"')
                    .append(franja.name().equals(elegida) ? " selected" : "")
                    .append('>').append(franja.etiqueta()).append("</option>\n");
        }
        return html.append("</select>\n").toString();
    }

    private static String tablaCitas(ResultadoAgendaCambios agenda) {
        if (agenda.citas().isEmpty()) {
            return "<p>No tiene citas pendientes.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Fecha y hora</th><th>Tipo</th><th>Lugar</th>"
                + "<th>Cambio</th></tr></thead>\n<tbody>\n");
        for (CitaCambiable cita : agenda.citas()) {
            html.append("<tr><td>").append(cita.fechaHora().format(FECHA_HORA))
                    .append("</td><td>").append(tipo(cita.tipo()))
                    .append("</td><td>").append(escapar(cita.lugar()))
                    .append("</td><td>").append(cita.solicitudPendiente() ? "Solicitud pendiente"
                            : "<a href=\"" + escapar(enlacePedirCambio(agenda.idPaciente(), cita.idCita()))
                            + "\">Pedir cambio</a>")
                    .append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String tablaSolicitudes(List<ResultadoSolicitudCambio> solicitudes) {
        if (solicitudes.isEmpty()) {
            return "<p>No ha pedido ningún cambio.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Cita del</th><th>Pedida el</th><th>Motivo</th>"
                + "<th>Opciones preferidas</th><th>Estado</th></tr></thead>\n<tbody>\n");
        for (ResultadoSolicitudCambio solicitud : solicitudes) {
            html.append("<tr><td>").append(fecha(solicitud.fechaHoraCita()))
                    .append("</td><td>").append(fecha(solicitud.registradaEn()))
                    .append("</td><td>").append(escapar(solicitud.motivo()))
                    .append("</td><td>").append(solicitud.preferencias().stream()
                            .map(p -> p.fecha().format(FECHA) + " (" + p.franja().etiqueta() + ")")
                            .collect(Collectors.joining("; ")))
                    .append("</td><td>").append(solicitud.estado().etiqueta())
                    .append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String tipo(TipoCita tipo) {
        return tipo == TipoCita.PRUEBA_DIAGNOSTICA ? "Prueba diagnóstica" : "Consulta";
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora.format(FECHA_HORA);
    }

    private static String mensajeError(RespuestaCambiosCitas respuesta) {
        return error(tituloError(respuesta.error()), respuesta.mensajeError());
    }

    private static String tituloError(TipoError tipo) {
        return switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede pedir el cambio";
        };
    }
}

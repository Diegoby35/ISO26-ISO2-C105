package es.uclm.esi.iso2.cliente.web.paciente.confirmaciones;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.format.DateTimeFormatter;
import java.util.List;

import es.uclm.esi.iso2.cliente.web.paciente.citas.VistaCitasPacienteHtml;
import es.uclm.esi.iso2.cliente.web.paciente.confirmaciones.RespuestaConfirmacionCitas.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.CitaConfirmable;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ResultadoAgendaConfirmaciones;

/**
 * HTML del CU02 - Confirmación de citas programadas. La agenda muestra las citas pendientes con una casilla en
 * las que faltan por confirmar (CA1) y el estado de cada una, «Pendiente de confirmar» o «Confirmada» con la
 * fecha de la confirmación (CA3). Todo dato externo pasa por {@code escapar}. Solo muestra lo que envía el
 * servidor: datos de planificación, sin información clínica (D-05).
 */
public final class VistaConfirmacionCitasHtml {

    static final String TITULO = "CU02 - Confirmar mis citas";
    static final String PENDIENTE = "Pendiente de confirmar";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaConfirmacionCitasHtml() {
    }

    /** Enlace a la agenda de confirmación de un paciente, para el menú o para otros casos de uso. */
    public static String enlaceConfirmarCitas(String idPaciente) {
        return ConfirmacionCitasHttp.RUTA_CONFIRMAR_CITAS + "?idPaciente=" + url(idPaciente);
    }

    /** Formulario de acceso con el paciente (SSO simulado). */
    public static String acceso() {
        return cabecera(TITULO) + formularioPaciente() + pie();
    }

    /**
     * Agenda del paciente con las casillas para confirmar, o el error que impide verla.
     *
     * @param aviso       mensaje tras confirmar, o null
     * @param errorAccion error al confirmar, o null
     */
    public static String agenda(String idPaciente, RespuestaConfirmacionCitas respuesta, String aviso,
                                RespuestaConfirmacionCitas errorAccion) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            html.append(mensajeError(respuesta));
            if (respuesta.error() == TipoError.PERMISOS) {
                return html.append("<p><a href=\"").append(ConfirmacionCitasHttp.RUTA_CONFIRMAR_CITAS)
                        .append("\">Volver al acceso</a></p>\n").append(pie()).toString();
            }
            return html.append(formularioPaciente()).append(pie()).toString();
        }
        ResultadoAgendaConfirmaciones agenda = respuesta.agenda();
        if (aviso != null && !aviso.isBlank()) {
            html.append(aviso(aviso));
        }
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(mensajeError(errorAccion));
        }
        return html.append("<p>Paciente: <strong>").append(escapar(agenda.idPaciente())).append("</strong></p>\n")
                .append("<h2>Mis citas pendientes (").append(agenda.citas().size()).append(")</h2>\n")
                .append(tabla(agenda))
                .append("<p><a href=\"").append(VistaCitasPacienteHtml.enlaceCitas(agenda.idPaciente()))
                .append("\">Ver todas mis citas (CU01)</a></p>\n")
                .append(pie()).toString();
    }

    private static String formularioPaciente() {
        return "<form method=\"get\" action=\"" + ConfirmacionCitasHttp.RUTA_CONFIRMAR_CITAS + "\">\n"
                + campo("idPaciente", "Paciente (identificador del SSO simulado)", null)
                + "<button type=\"submit\">Ver mis citas</button>\n</form>\n";
    }

    private static String tabla(ResultadoAgendaConfirmaciones agenda) {
        List<CitaConfirmable> citas = agenda.citas();
        if (citas.isEmpty()) {
            return "<p>No tiene citas pendientes.</p>\n";
        }
        boolean hayPorConfirmar = !agenda.porConfirmar().isEmpty();
        StringBuilder html = new StringBuilder();
        if (hayPorConfirmar) {
            html.append("<p>Marque las citas a las que va a acudir y pulse «Confirmar las citas marcadas». "
                            + "Si después le cambian la fecha o la hora de una cita, tendrá que confirmarla otra vez.</p>\n")
                    .append("<form method=\"post\" action=\"").append(ConfirmacionCitasHttp.RUTA_CONFIRMAR).append("\">\n")
                    .append(oculto("idPaciente", agenda.idPaciente())).append('\n');
        } else {
            html.append("<p>Ya tiene todas sus citas pendientes confirmadas.</p>\n");
        }
        html.append("<table>\n<thead><tr><th>Confirmar</th><th>Fecha</th><th>Hora</th><th>Lugar</th><th>Tipo</th>")
                .append("<th>Estado</th></tr></thead>\n<tbody>\n");
        int fila = 0;
        for (CitaConfirmable cita : citas) {
            fila++;
            html.append("<tr><td>").append(casilla(cita, fila))
                    .append("</td><td>").append(cita.fechaHora().format(FECHA))
                    .append("</td><td>").append(cita.fechaHora().format(HORA))
                    .append("</td><td>").append(escapar(cita.lugar()))
                    .append("</td><td>").append(tipo(cita.tipo()))
                    .append("</td><td>").append(estado(cita))
                    .append("</td></tr>\n");
        }
        html.append("</tbody></table>\n");
        if (hayPorConfirmar) {
            html.append("<button type=\"submit\">Confirmar las citas marcadas</button>\n</form>\n");
        }
        return html.toString();
    }

    private static String casilla(CitaConfirmable cita, int fila) {
        if (cita.confirmada()) {
            return "-";
        }
        String id = ConfirmacionCitasHttp.PREFIJO_CITA + String.format("%03d", fila);
        return "<input type=\"checkbox\" id=\"" + id + "\" name=\"" + id + "\" value=\"" + escapar(cita.idCita())
                + "\" aria-label=\"Confirmar la cita del " + cita.fechaHora().format(FECHA_HORA) + "\">";
    }

    private static String estado(CitaConfirmable cita) {
        if (cita.confirmada()) {
            return "Confirmada el " + cita.confirmadaEn().format(FECHA_HORA);
        }
        return PENDIENTE + (cita.estado() == EstadoCita.REPROGRAMADA ? " (reprogramada)" : "");
    }

    private static String tipo(TipoCita tipo) {
        return tipo == TipoCita.PRUEBA_DIAGNOSTICA ? "Prueba diagnóstica" : "Consulta";
    }

    private static String mensajeError(RespuestaConfirmacionCitas respuesta) {
        return error(tituloError(respuesta.error()), respuesta.mensajeError());
    }

    private static String tituloError(TipoError tipo) {
        return switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise la selección";
            case CONFLICTO -> "No se ha podido confirmar";
        };
    }
}

package es.uclm.esi.iso2.cliente.web.administracion.citas;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campoConId;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.administracion.citas.ResultadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Vista del CU25: el panel con los formularios para programar y consultar citas, y la tabla de citas con
 * las acciones de reprogramar y cancelar (la realización la registra el médico, CU20 y D-20). Todo texto que viene de fuera se escapa.
 *
 * <p>Las acciones se ofrecen en todas las citas: es el servidor quien decide si la transición es válida
 * (por ejemplo, no se reprograma una cita realizada, D-12) y la vista muestra su error si no lo es.
 */
public final class VistaCitasHtml {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaCitasHtml() {
    }

    /**
     * Panel del administrativo: programar una cita, consultar el historial de un paciente y consultar una cita.
     *
     * @param idAdministrativo administrativo, para dejarlo rellenado
     * @param anterior         datos del último intento de programar, para conservarlos; o null
     * @param respuesta        respuesta con el error del último intento de programar; o null
     */
    public static String panel(String idAdministrativo, FormularioCita anterior, RespuestaCitas respuesta) {
        FormularioCita datos = anterior != null ? anterior : new FormularioCita(null, null, null, null, null, null);
        StringBuilder html = new StringBuilder(cabecera("Gestión de citas"));
        if (respuesta != null && !respuesta.esCorrecta()) {
            html.append(error(respuesta));
        }
        html.append("<section>\n<h2>Programar una cita</h2>\n")
                .append("<form method=\"post\" action=\"").append(CitasHttp.RUTA_PROGRAMAR).append("\">\n")
                .append(campoAdministrativo(idAdministrativo, "Programar"))
                .append(campo("idPaciente", "Paciente", datos.idPaciente()))

                .append("<label for=\"tipoCita\">Tipo de cita</label>\n<select id=\"tipoCita\" name=\"tipoCita\">\n");
        for (TipoCita tipo : TipoCita.values()) {
            html.append("<option value=\"").append(tipo).append('"')
                    .append(tipo.name().equals(datos.tipoCita()) ? " selected" : "").append('>')
                    .append(tipo == TipoCita.CONSULTA ? "Consulta (requiere médico)"
                            : "Prueba diagnóstica (requiere sala o equipo)")
                    .append("</option>\n");
        }
        html.append("</select>\n")
                .append(campo("idDoctor", "Médico", datos.idDoctor()))
                .append(campo("idSalaOEquipo", "Sala o equipo", datos.idSalaOEquipo()))
                .append(campo("idSolicitud", "Solicitud de prueba (opcional)", datos.idSolicitud()))
                .append(campo("fechaHora", "Fecha y hora", "datetime-local", datos.fechaHora()))
                .append("<button type=\"submit\">Programar cita</button>\n</form>\n</section>\n")
                .append("<section>\n<h2>Historial de un paciente</h2>\n")
                .append("<form method=\"get\" action=\"").append(CitasHttp.RUTA_HISTORIAL).append("\">\n")
                .append(campoAdministrativo(idAdministrativo, "Historial"))
                .append(campoConId("idPacienteHistorial", "idPaciente", "Paciente", "text", null))
                .append("<button type=\"submit\">Ver historial</button>\n</form>\n</section>\n")
                .append("<section>\n<h2>Consultar una cita</h2>\n")
                .append("<form method=\"get\" action=\"").append(CitasHttp.RUTA_DETALLE).append("\">\n")
                .append(campoAdministrativo(idAdministrativo, "Detalle"))
                .append(campo("idCita", "Cita", null))
                .append("<button type=\"submit\">Consultar cita</button>\n</form>\n</section>\n");
        return html.append(pie()).toString();
    }

    /**
     * Tabla de citas con sus acciones, o el error de la operación.
     *
     * @param idAdministrativo administrativo que opera, para reenviarlo con cada acción
     * @param titulo           título de la página
     * @param respuesta        citas devueltas por el servidor, o el error
     */
    public static String citas(String idAdministrativo, String titulo, RespuestaCitas respuesta) {
        if (!respuesta.esCorrecta()) {
            return cabecera("Gestión de citas") + error(respuesta) + volver(idAdministrativo) + pie();
        }
        StringBuilder html = new StringBuilder(cabecera(titulo));
        if (respuesta.citas().size() == 1) {
            html.append(PaginaHtml.aviso(respuesta.citas().get(0).getMensaje()));
        }
        if (respuesta.citas().isEmpty()) {
            html.append("<p>No hay citas.</p>\n");
        } else {
            html.append("<table>\n<tr><th>Cita</th><th>Paciente</th><th>Tipo</th><th>Médico</th>")
                    .append("<th>Sala o equipo</th><th>Fecha y hora</th><th>Estado</th><th>Acciones</th></tr>\n");
            for (ResultadoCita cita : respuesta.citas()) {
                html.append("<tr><td>").append(escapar(cita.getIdCita())).append("</td><td>")
                        .append("<a href=\"").append(enlaceHistorial(idAdministrativo, cita.getIdPaciente()))
                        .append("\">").append(escapar(cita.getIdPaciente())).append("</a></td><td>")
                        .append(cita.getTipoCita()).append("</td><td>").append(escapar(cita.getIdDoctor()))
                        .append("</td><td>").append(escapar(cita.getIdSalaOEquipo())).append("</td><td>")
                        .append(fecha(cita.getFechaHora())).append("</td><td>").append(cita.getEstado())
                        .append("</td><td>").append(acciones(idAdministrativo, cita.getIdCita()))
                        .append("</td></tr>\n");
            }
            html.append("</table>\n");
        }
        return html.append(volver(idAdministrativo)).append(pie()).toString();
    }

    /** Enlace al historial de citas de un paciente. Lo pueden usar otros casos de uso. */
    public static String enlaceHistorial(String idAdministrativo, String idPaciente) {
        return CitasHttp.RUTA_HISTORIAL + "?idAdministrativo=" + url(idAdministrativo)
                + "&amp;idPaciente=" + url(idPaciente);
    }

    private static String acciones(String idAdministrativo, String idCita) {
        return "<form method=\"post\" action=\"" + CitasHttp.RUTA_REPROGRAMAR + "\">"
                + oculto("idAdministrativo", idAdministrativo) + oculto("idCita", idCita)
                + "<input name=\"fechaHora\" type=\"datetime-local\" aria-label=\"Nueva fecha y hora\">"
                + "<button type=\"submit\">Reprogramar</button></form>"
                + accion(CitasHttp.RUTA_CANCELAR, "Cancelar", idAdministrativo, idCita);
    }

    private static String accion(String ruta, String texto, String idAdministrativo, String idCita) {
        return "<form method=\"post\" action=\"" + ruta + "\">" + oculto("idAdministrativo", idAdministrativo)
                + oculto("idCita", idCita) + "<button type=\"submit\">" + texto + "</button></form>";
    }

    private static String campoAdministrativo(String idAdministrativo, String sufijo) {
        return campoConId("idAdministrativo" + sufijo, "idAdministrativo",
                "Administrativo (identificador del SSO simulado)", "text", idAdministrativo);
    }

    private static String volver(String idAdministrativo) {
        return "<p><a href=\"" + CitasHttp.RUTA_CITAS + "?idAdministrativo=" + url(idAdministrativo)
                + "\">Volver a la gestión de citas</a></p>\n";
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FORMATO_FECHA);
    }

    private static String error(RespuestaCitas respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        return PaginaHtml.error(titulo, respuesta.mensaje());
    }
}

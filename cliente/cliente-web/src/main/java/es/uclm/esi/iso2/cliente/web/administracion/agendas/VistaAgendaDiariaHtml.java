package es.uclm.esi.iso2.cliente.web.administracion.agendas;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.util.List;

import es.uclm.esi.iso2.servidor.administracion.agendas.ResultadoEventoAgenda;

/**
 * Generador de HTML para la gestión de la agenda diaria de los médicos (CU27).
 */
public final class VistaAgendaDiariaHtml {

    private VistaAgendaDiariaHtml() {
    }

    public static String enlaceAgendaDiaria(String idAdministrativo) {
        return AgendaDiariaHttp.RUTA_AGENDA_DIARIA + "?idAdministrativo=" + url(idAdministrativo);
    }

    public static String enlaceConsulta(String idAdministrativo, String idDoctor, String fecha) {
        return AgendaDiariaHttp.RUTA_AGENDA_DIARIA + "?idAdministrativo=" + url(idAdministrativo)
                + "&amp;idDoctor=" + url(idDoctor) + "&amp;fecha=" + url(fecha);
    }

    public static String enlaceModificar(String idAdministrativo, String idEvento) {
        return AgendaDiariaHttp.RUTA_MODIFICAR + "?idAdministrativo=" + url(idAdministrativo)
                + "&amp;idEvento=" + url(idEvento);
    }

    public static String enlaceCrear(String idAdministrativo, String idDoctor, String fecha) {
        return AgendaDiariaHttp.RUTA_CREAR + "?idAdministrativo=" + url(idAdministrativo)
                + "&amp;idDoctor=" + url(idDoctor) + "&amp;fecha=" + url(fecha);
    }

    public static String pantallaConsulta(String idAdmin, String idDoctor, String fecha,
                                          RespuestaAgendaDiaria respuesta, String mensajeAviso) {
        StringBuilder html = new StringBuilder();
        html.append(cabecera("CU27 - Gestión de agenda diaria de los médicos"));

        if (mensajeAviso != null && !mensajeAviso.isBlank()) {
            html.append(aviso(mensajeAviso));
        }

        if (respuesta != null && !respuesta.esCorrecta()) {
            html.append(error("Error en la consulta", respuesta.mensajeError()));
        }

        // Formulario de filtrado
        html.append("<form method=\"GET\" action=\"").append(AgendaDiariaHttp.RUTA_AGENDA_DIARIA).append("\">\n")
                .append(campo("idAdministrativo", "Identificador administrativo", idAdmin))
                .append(campo("idDoctor", "Identificador del doctor", idDoctor))
                .append(campo("fecha", "Fecha (AAAA-MM-DD)", fecha))
                .append("<button type=\"submit\">Consultar agenda</button>\n")
                .append("</form>\n");

        // Si hay resultados correctos, mostrar la lista
        if (respuesta != null && respuesta.esCorrecta()) {
            html.append("<h3>Agenda de ").append(escapar(idDoctor)).append(" para el día ").append(escapar(fecha)).append("</h3>\n");
            List<ResultadoEventoAgenda> lista = respuesta.eventos();
            if (lista.isEmpty()) {
                html.append("<p>No hay eventos programados para este doctor en la fecha indicada.</p>\n");
            } else {
                html.append("<table>\n<thead><tr>")
                        .append("<th>ID</th><th>Horario</th><th>Tipo</th><th>Descripción</th><th>Acciones</th>")
                        .append("</tr></thead>\n<tbody>\n");
                for (ResultadoEventoAgenda ev : lista) {
                    html.append("<tr>\n")
                            .append("<td>").append(escapar(ev.id())).append("</td>\n")
                            .append("<td>").append(ev.horaInicio()).append(" - ").append(ev.horaFin()).append("</td>\n")
                            .append("<td>").append(escapar(ev.tipo().name())).append("</td>\n")
                            .append("<td>").append(escapar(ev.descripcion())).append("</td>\n")
                            .append("<td><a href=\"").append(enlaceModificar(idAdmin, ev.id())).append("\">Modificar</a></td>\n")
                            .append("</tr>\n");
                }
                html.append("</tbody></table>\n");
            }

            // Enlace para añadir nuevo evento
            html.append("<p><a class=\"boton\" href=\"").append(enlaceCrear(idAdmin, idDoctor, fecha))
                    .append("\">+ Añadir nuevo evento a la agenda</a></p>\n");
        }

        html.append(pie());
        return html.toString();
    }

    public static String pantallaCrear(String idAdmin, FormularioEvento form, RespuestaAgendaDiaria error) {
        StringBuilder html = new StringBuilder();
        html.append(cabecera("CU27 - Crear evento en agenda diaria"));

        if (error != null && !error.esCorrecta()) {
            html.append(error("No se pudo crear el evento", error.mensajeError()));
        }

        html.append("<form method=\"POST\" action=\"").append(AgendaDiariaHttp.RUTA_CREAR).append("\">\n")
                .append(campo("idAdministrativo", "Identificador administrativo", idAdmin))
                .append(campo("idDoctor", "Identificador del doctor", form.idDoctor()))
                .append(campo("fecha", "Fecha (AAAA-MM-DD)", form.fecha()))
                .append(campo("horaInicio", "Hora inicio (HH:MM)", form.horaInicio()))
                .append(campo("horaFin", "Hora fin (HH:MM)", form.horaFin()))
                .append("<label for=\"tipo\">Tipo de evento</label>\n")
                .append("<select id=\"tipo\" name=\"tipo\">\n")
                .append(opcion("CONSULTA", "Consulta", form.tipo()))
                .append(opcion("GUARDIA", "Guardia", form.tipo()))
                .append(opcion("REUNION", "Reunión", form.tipo()))
                .append(opcion("DOCENCIA", "Docencia", form.tipo()))
                .append(opcion("OTRO", "Otro", form.tipo()))
                .append("</select>\n")
                .append(campo("descripcion", "Descripción / Observaciones", form.descripcion()))
                .append("<button type=\"submit\">Guardar evento</button>\n")
                .append("</form>\n")
                .append("<p><a href=\"").append(enlaceConsulta(idAdmin, form.idDoctor(), form.fecha()))
                .append("\">Volver a la agenda</a></p>\n")
                .append(pie());
        return html.toString();
    }

    public static String pantallaModificar(String idAdmin, String idEvento, FormularioEvento form, RespuestaAgendaDiaria error) {
        StringBuilder html = new StringBuilder();
        html.append(cabecera("CU27 - Modificar evento de agenda"));

        if (error != null && !error.esCorrecta()) {
            html.append(error("No se pudo modificar el evento", error.mensajeError()));
        }

        html.append("<form method=\"POST\" action=\"").append(AgendaDiariaHttp.RUTA_MODIFICAR).append("\">\n")
                .append(oculto("idAdministrativo", idAdmin))
                .append(oculto("idEvento", idEvento))
                .append(oculto("idDoctor", form.idDoctor()))
                .append(oculto("fecha", form.fecha()))
                .append("<p><strong>Doctor:</strong> ").append(escapar(form.idDoctor())).append("</p>\n")
                .append("<p><strong>Fecha:</strong> ").append(escapar(form.fecha())).append("</p>\n")
                .append(campo("horaInicio", "Nueva hora inicio (HH:MM)", form.horaInicio()))
                .append(campo("horaFin", "Nueva hora fin (HH:MM)", form.horaFin()))
                .append("<label for=\"tipo\">Tipo de evento</label>\n")
                .append("<select id=\"tipo\" name=\"tipo\">\n")
                .append(opcion("CONSULTA", "Consulta", form.tipo()))
                .append(opcion("GUARDIA", "Guardia", form.tipo()))
                .append(opcion("REUNION", "Reunión", form.tipo()))
                .append(opcion("DOCENCIA", "Docencia", form.tipo()))
                .append(opcion("OTRO", "Otro", form.tipo()))
                .append("</select>\n")
                .append(campo("descripcion", "Descripción / Observaciones", form.descripcion()))
                .append("<button type=\"submit\">Guardar cambios</button>\n")
                .append("</form>\n")
                .append("<p><a href=\"").append(enlaceConsulta(idAdmin, form.idDoctor(), form.fecha()))
                .append("\">Volver a la agenda</a></p>\n")
                .append(pie());
        return html.toString();
    }

    public static String pantallaError(String idAdmin, RespuestaAgendaDiaria error) {
        return cabecera("CU27 - Error en evento")
                + error("Error al consultar el evento", error.mensajeError())
                + "<p><a href=\"" + enlaceAgendaDiaria(idAdmin) + "\">Volver a la gestión de agendas</a></p>\n"
                + pie();
    }

    private static String opcion(String valor, String etiqueta, String seleccionado) {
        boolean sel = valor.equalsIgnoreCase(seleccionado);
        return "<option value=\"" + valor + "\"" + (sel ? " selected" : "") + ">" + etiqueta + "</option>\n";
    }
}

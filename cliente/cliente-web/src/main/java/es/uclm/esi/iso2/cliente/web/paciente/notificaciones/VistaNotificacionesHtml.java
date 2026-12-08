package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoInstruccionesPreparacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoNotificacionCita;

/**
 * Vista HTML del CU05 (D-17, D-43): el buzón de recordatorios del paciente, con un botón para marcar como leído
 * cada recordatorio nuevo, y las instrucciones de preparación de la cita elegida. No tiene ningún botón para
 * programar ni remitir recordatorios: eso lo hace el sistema.
 */
public final class VistaNotificacionesHtml {

    static final String TITULO = "Notificaciones y recordatorios de citas (CU05)";

    private VistaNotificacionesHtml() {
    }

    /** Enlace al buzón de un paciente, para el menú de inicio. */
    public static String enlaceBuzon(String idPaciente) {
        return NotificacionesHttp.RUTA_NOTIFICACIONES + "?paciente=" + url(idPaciente);
    }

    /** Pide el identificador del paciente cuando no viene en la petición. */
    public static String acceso() {
        return cabecera(TITULO)
                + "<form method=\"get\" action=\"" + NotificacionesHttp.RUTA_NOTIFICACIONES + "\">\n"
                + "<label>Identificador de paciente <input type=\"text\" name=\"paciente\"></label>\n"
                + "<button type=\"submit\">Consultar mis recordatorios</button>\n</form>\n"
                + pie();
    }

    public static String renderizar(RespuestaNotificaciones datos) {
        StringBuilder cuerpo = new StringBuilder();
        cuerpo.append("<p>Paciente: ").append(escapar(datos.idPaciente())).append("</p>\n");
        if (datos.mensajeExito() != null) {
            cuerpo.append(aviso(datos.mensajeExito()));
        }
        if (datos.mensajeError() != null) {
            cuerpo.append(error("No se ha podido completar", datos.mensajeError()));
        }

        if (datos.recordatorios().isEmpty()) {
            cuerpo.append("<p>No tiene recordatorios de citas.</p>\n");
        } else {
            cuerpo.append("<table>\n<thead><tr><th>Cita</th><th>Canal</th><th>Fecha de la cita</th><th>Recordatorio</th>")
                  .append("<th>Preparación previa</th><th>Estado</th><th></th></tr></thead>\n<tbody>\n");
            for (ResultadoNotificacionCita n : datos.recordatorios()) {
                cuerpo.append("<tr><td>").append(escapar(n.idCita())).append("</td>")
                      .append("<td>").append(n.canal()).append("</td>")
                      .append("<td>").append(n.fechaHoraCita()).append("</td>")
                      .append("<td>").append(escapar(n.titulo())).append("</td>")
                      .append("<td>").append(escapar(n.instruccionesPreparacion())).append("</td>")
                      .append("<td>").append(n.estado() == EstadoNotificacion.LEIDA ? "Leído" : "Nuevo").append("</td>")
                      .append("<td><a href=\"").append(enlaceBuzon(datos.idPaciente())).append("&amp;cita=")
                      .append(url(n.idCita())).append("\">Ver instrucciones</a>");
                if (n.estado() == EstadoNotificacion.ENVIADA) {
                    cuerpo.append("\n<form method=\"post\" action=\"").append(NotificacionesHttp.RUTA_MARCAR_LEIDA).append("\">")
                          .append(oculto("paciente", datos.idPaciente()))
                          .append(oculto("notificacion", n.idNotificacion()))
                          .append("<button type=\"submit\">Marcar como leído</button></form>");
                }
                cuerpo.append("</td></tr>\n");
            }
            cuerpo.append("</tbody>\n</table>\n");
        }

        ResultadoInstruccionesPreparacion inst = datos.instrucciones();
        if (inst != null) {
            cuerpo.append("<h2>Instrucciones de preparación de la cita ").append(escapar(inst.idCita())).append("</h2>\n<ul>\n")
                  .append("<li><strong>Prueba o consulta:</strong> ").append(escapar(inst.nombrePruebaOConsulta())).append("</li>\n")
                  .append("<li><strong>Fecha y hora:</strong> ").append(inst.fechaHoraCita()).append("</li>\n")
                  .append("<li><strong>Preparación:</strong> ").append(escapar(inst.resumenFormateado())).append("</li>\n")
                  .append("</ul>\n");
        }
        return cabecera(TITULO) + cuerpo + pie();
    }
}

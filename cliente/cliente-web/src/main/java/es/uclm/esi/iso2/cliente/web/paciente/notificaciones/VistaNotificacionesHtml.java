package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoInstruccionesPreparacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoNotificacionCita;

/** Vista HTML para que el paciente reciba sus recordatorios y consulte la preparación previa (CU05). */
public final class VistaNotificacionesHtml {

    static final String TITULO = "Notificaciones y recordatorios de citas (CU05)";

    private VistaNotificacionesHtml() {
    }

    public static String renderizar(RespuestaNotificaciones datos) {
        StringBuilder cuerpo = new StringBuilder();

        if (datos.mensajeExito() != null) {
            cuerpo.append("<p><strong>").append(PaginaHtml.escapar(datos.mensajeExito())).append("</strong></p>");
        }
        if (datos.mensajeError() != null) {
            cuerpo.append("<p class='error' role='alert'><strong>").append(PaginaHtml.escapar(datos.mensajeError())).append("</strong></p>");
        }

        cuerpo.append("<form method='get' action='" + NotificacionesHttp.RUTA_NOTIFICACIONES + "'>")
              .append("<label>Identificador de paciente: <input type='text' name='paciente' value='")
              .append(PaginaHtml.escapar(datos.idPaciente())).append("'/></label> ")
              .append("<button type='submit'>Consultar mis recordatorios</button>")
              .append("</form>");

        cuerpo.append("<form method='post' action='" + NotificacionesHttp.RUTA_PROCESAR + "' style='margin-top:8px'>")
              .append("<input type='hidden' name='paciente' value='").append(PaginaHtml.escapar(datos.idPaciente())).append("'/>")
              .append("<label>Antelación (h): <input type='number' name='antelacion' value='24' min='1'/></label> ")
              .append("<label>Canal: <select name='canal'>")
              .append("<option value='APP_MOVIL'>App Móvil</option>")
              .append("<option value='CORREO_ELECTRONICO'>Correo Electrónico</option>")
              .append("<option value='SMS'>SMS</option>")
              .append("</select></label> ")
              .append("<button type='submit'>Programar y remitir recordatorios pendientes</button>")
              .append("</form>");

        if (datos.recordatorios().isEmpty()) {
            cuerpo.append("<p>No hay recordatorios recibidos para este paciente.</p>");
        } else {
            cuerpo.append("<table border='1' cellpadding='6'><thead><tr>")
                  .append("<th>Cita</th><th>Canal</th><th>Fecha cita</th><th>Título</th><th>Preparación previa</th><th>Estado</th><th>Acción</th>")
                  .append("</tr></thead><tbody>");
            for (ResultadoNotificacionCita n : datos.recordatorios()) {
                cuerpo.append("<tr>")
                      .append("<td>").append(PaginaHtml.escapar(n.idCita())).append("</td>")
                      .append("<td>").append(n.canal()).append("</td>")
                      .append("<td>").append(n.fechaHoraCita()).append("</td>")
                      .append("<td>").append(PaginaHtml.escapar(n.titulo())).append("</td>")
                      .append("<td>").append(PaginaHtml.escapar(n.instruccionesPreparacion())).append("</td>")
                      .append("<td>").append(n.estado()).append("</td>")
                      .append("<td><a href='" + NotificacionesHttp.RUTA_NOTIFICACIONES + "?paciente=").append(PaginaHtml.url(datos.idPaciente()))
                      .append("&amp;cita=").append(PaginaHtml.url(n.idCita())).append("'>Ver instrucciones</a></td>")
                      .append("</tr>");
            }
            cuerpo.append("</tbody></table>");
        }

        ResultadoInstruccionesPreparacion inst = datos.instrucciones();
        if (inst != null) {
            cuerpo.append("<h2>Instrucciones de preparación previa - Cita ").append(PaginaHtml.escapar(inst.idCita())).append("</h2>")
                  .append("<ul>")
                  .append("<li><strong>Prueba / Consulta:</strong> ").append(PaginaHtml.escapar(inst.nombrePruebaOConsulta())).append("</li>")
                  .append("<li><strong>Fecha y hora:</strong> ").append(inst.fechaHoraCita()).append("</li>")
                  .append("<li><strong>Preparación:</strong> ").append(PaginaHtml.escapar(inst.resumenFormateado())).append("</li>")
                  .append("</ul>");
        }

        return PaginaHtml.cabecera(TITULO) + cuerpo + PaginaHtml.pie();
    }
}
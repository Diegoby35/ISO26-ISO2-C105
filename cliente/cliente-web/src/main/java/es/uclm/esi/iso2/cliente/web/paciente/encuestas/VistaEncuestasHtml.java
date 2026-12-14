package es.uclm.esi.iso2.cliente.web.paciente.encuestas;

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

import es.uclm.esi.iso2.cliente.web.paciente.encuestas.RespuestaEncuestas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.encuestas.EncuestaSatisfaccion;
import es.uclm.esi.iso2.servidor.paciente.encuestas.PruebaEncuesta;
import es.uclm.esi.iso2.servidor.paciente.encuestas.ResultadoEncuestas;

/**
 * HTML del CU09 - Responder encuesta de satisfacción. Muestra las pruebas realizadas del paciente (CA1): las que
 * puede valorar, cada una con su formulario de puntuación de 1 a 5 y comentario opcional (CA2), y las ya valoradas
 * con su respuesta, sin formulario (CA3). Todo dato externo pasa por {@code escapar}. Solo muestra lo que envía el
 * servidor, sin información clínica (D-05).
 */
public final class VistaEncuestasHtml {

    static final String TITULO = "CU09 - Valorar mis pruebas";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private VistaEncuestasHtml() {
    }

    /** Enlace a las encuestas de un paciente, para el menú o para otros casos de uso. */
    public static String enlaceEncuestas(String idPaciente) {
        return EncuestasHttp.RUTA_ENCUESTAS + "?idPaciente=" + url(idPaciente);
    }

    /** Formulario de acceso con el paciente (SSO simulado). */
    public static String acceso() {
        return cabecera(TITULO) + formularioPaciente() + pie();
    }

    /**
     * Pruebas del paciente con su encuesta, o el error que impide verlas.
     *
     * @param aviso            confirmación tras valorar, o null
     * @param errorAccion      error al valorar, o null
     * @param idPruebaError    prueba en la que falló, para conservar el comentario escrito
     * @param comentarioError  comentario que había escrito el paciente
     */
    public static String encuestas(String idPaciente, RespuestaEncuestas respuesta, String aviso,
                                   RespuestaEncuestas errorAccion, String idPruebaError, String comentarioError) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            html.append(mensajeError(respuesta));
            if (respuesta.error() == TipoError.PERMISOS) {
                return html.append("<p><a href=\"").append(EncuestasHttp.RUTA_ENCUESTAS)
                        .append("\">Volver al acceso</a></p>\n").append(pie()).toString();
            }
            return html.append(formularioPaciente()).append(pie()).toString();
        }
        ResultadoEncuestas encuestas = respuesta.encuestas();
        if (aviso != null && !aviso.isBlank()) {
            html.append(aviso(aviso));
        }
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(mensajeError(errorAccion));
        }
        return html.append("<p>Paciente: <strong>").append(escapar(encuestas.idPaciente())).append("</strong></p>\n")
                .append("<h2>Pruebas por valorar (").append(encuestas.porResponder().size()).append(")</h2>\n")
                .append("<p>Puntúe de 1 (muy mal) a 5 (muy bien) cómo le atendieron en cada prueba. El comentario es "
                        + "opcional. Cada prueba se valora una sola vez.</p>\n")
                .append(porResponder(encuestas, idPruebaError, comentarioError))
                .append("<h2>Pruebas ya valoradas (").append(encuestas.respondidas().size()).append(")</h2>\n")
                .append(respondidas(encuestas.respondidas()))
                .append(pie()).toString();
    }

    private static String formularioPaciente() {
        return "<form method=\"get\" action=\"" + EncuestasHttp.RUTA_ENCUESTAS + "\">\n"
                + campo("idPaciente", "Paciente (identificador del SSO simulado)", null)
                + "<button type=\"submit\">Ver mis pruebas</button>\n</form>\n";
    }

    private static String porResponder(ResultadoEncuestas encuestas, String idPruebaError, String comentarioError) {
        List<PruebaEncuesta> pruebas = encuestas.porResponder();
        if (pruebas.isEmpty()) {
            return "<p>No tiene pruebas por valorar.</p>\n";
        }
        StringBuilder html = new StringBuilder();
        int fila = 0;
        for (PruebaEncuesta prueba : pruebas) {
            fila++;
            String comentario = prueba.idPrueba().equals(idPruebaError) ? comentarioError : "";
            html.append("<section>\n<h3>").append(escapar(prueba.tipoPrueba())).append(", realizada el ")
                    .append(prueba.fechaRealizacion().format(FECHA)).append("</h3>\n")
                    .append("<form method=\"post\" action=\"").append(EncuestasHttp.RUTA_RESPONDER).append("\">\n")
                    .append(oculto("idPaciente", encuestas.idPaciente())).append('\n')
                    .append(oculto("idPrueba", prueba.idPrueba())).append('\n')
                    .append("<fieldset><legend>Puntuación</legend>\n");
            for (int valor = EncuestaSatisfaccion.PUNTUACION_MINIMA; valor <= EncuestaSatisfaccion.PUNTUACION_MAXIMA;
                 valor++) {
                String id = "puntuacion-" + fila + "-" + valor;
                html.append("<input type=\"radio\" id=\"").append(id).append("\" name=\"puntuacion\" value=\"")
                        .append(valor).append("\"><label for=\"").append(id).append("\">").append(valor)
                        .append("</label>\n");
            }
            html.append("</fieldset>\n")
                    .append("<label for=\"comentario-").append(fila).append("\">Comentario (opcional, hasta 500 caracteres)</label>\n")
                    .append("<textarea id=\"comentario-").append(fila).append("\" name=\"comentario\" rows=\"3\">")
                    .append(escapar(comentario)).append("</textarea>\n")
                    .append("<button type=\"submit\">Enviar valoración</button>\n</form>\n</section>\n");
        }
        return html.toString();
    }

    private static String respondidas(List<PruebaEncuesta> pruebas) {
        if (pruebas.isEmpty()) {
            return "<p>Todavía no ha valorado ninguna prueba.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Prueba</th><th>Realizada el</th>"
                + "<th>Puntuación</th><th>Comentario</th><th>Valorada el</th></tr></thead>\n<tbody>\n");
        for (PruebaEncuesta prueba : pruebas) {
            html.append("<tr><td>").append(escapar(prueba.tipoPrueba()))
                    .append("</td><td>").append(prueba.fechaRealizacion().format(FECHA))
                    .append("</td><td>").append(prueba.puntuacion()).append(" de ")
                    .append(EncuestaSatisfaccion.PUNTUACION_MAXIMA)
                    .append("</td><td>").append(prueba.comentario() == null ? "-" : escapar(prueba.comentario()))
                    .append("</td><td>").append(prueba.respondidaEn().format(FECHA))
                    .append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String mensajeError(RespuestaEncuestas respuesta) {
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

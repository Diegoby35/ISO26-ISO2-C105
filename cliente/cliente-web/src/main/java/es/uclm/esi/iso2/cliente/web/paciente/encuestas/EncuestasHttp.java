package es.uclm.esi.iso2.cliente.web.paciente.encuestas;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU09 - Responder encuesta de satisfacción.
 *
 * <ul>
 *   <li>{@code GET /encuestas}: acceso, o las pruebas realizadas del paciente con su encuesta.</li>
 *   <li>{@code POST /encuestas/responder}: registra la valoración de una prueba y vuelve a mostrar la lista. Si
 *       hay un error, se vuelve con lo que había escrito el paciente en esa prueba. Un {@code GET} a esta ruta no
 *       registra nada.</li>
 * </ul>
 */
public final class EncuestasHttp {

    public static final String RUTA_ENCUESTAS = "/encuestas";
    public static final String RUTA_RESPONDER = RUTA_ENCUESTAS + "/responder";

    private EncuestasHttp() {
    }

    public static void atender(HttpExchange intercambio, EncuestasControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idPaciente = campos.get("idPaciente");
        String html;
        if (estaVacio(idPaciente)) {
            html = VistaEncuestasHtml.acceso();
        } else if (RUTA_RESPONDER.equals(ruta) && UtilidadesHttp.esPost(intercambio)) {
            html = responder(controlador, idPaciente, campos.get("idPrueba"), campos.get("puntuacion"),
                    campos.get("comentario"));
        } else {
            html = VistaEncuestasHtml.encuestas(idPaciente, controlador.consultarEncuestas(idPaciente), null, null,
                    null, null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    private static String responder(EncuestasControlador controlador, String idPaciente, String idPrueba,
                                    String puntuacion, String comentario) {
        RespuestaEncuestas respuesta = controlador.responder(idPaciente, idPrueba, puntuacion, comentario);
        RespuestaEncuestas encuestas = controlador.consultarEncuestas(idPaciente);
        if (respuesta.esCorrecta()) {
            return VistaEncuestasHtml.encuestas(idPaciente, encuestas, respuesta.respuesta().aviso(), null, null, null);
        }
        return VistaEncuestasHtml.encuestas(idPaciente, encuestas, null, respuesta, idPrueba, comentario);
    }
}

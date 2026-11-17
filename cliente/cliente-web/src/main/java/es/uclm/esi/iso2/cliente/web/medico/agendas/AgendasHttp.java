package es.uclm.esi.iso2.cliente.web.medico.agendas;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

/**
 * Atiende las peticiones HTTP del CU16. {@code AplicacionClienteWeb} registra esta ruta junto a las de
 * los demás casos de uso; así el CU16 no toca el código de arranque más que para registrarse.
 */
public final class AgendasHttp {

    public static final String RUTA_AGENDAS = "/agendas";
    public static final String RUTA_BLOQUEAR = RUTA_AGENDAS + "/bloquear";
    public static final String RUTA_DESBLOQUEAR = RUTA_AGENDAS + "/desbloquear";

    private AgendasHttp() {
    }

    /**
     * GET sin agenda muestra el formulario para abrirla; GET con médico y agenda muestra el detalle;
     * POST a /bloquear o /desbloquear cambia el hueco y vuelve a mostrar la agenda.
     */
    public static void atender(HttpExchange intercambio, AgendasControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = "POST".equals(intercambio.getRequestMethod());
        Map<String, String> campos = post
                ? leerCampos(new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8))
                : leerCampos(intercambio.getRequestURI().getRawQuery());
        String idMedico = campos.get("idMedico");
        String idAgenda = campos.get("idAgenda");
        String html;
        if (post && RUTA_BLOQUEAR.equals(ruta)) {
            html = VistaAgendasHtml.detalle(idMedico,
                    controlador.bloquear(idMedico, idAgenda, campos.get("hora"), campos.get("motivo")), idAgenda);
        } else if (post && RUTA_DESBLOQUEAR.equals(ruta)) {
            html = VistaAgendasHtml.detalle(idMedico,
                    controlador.desbloquear(idMedico, idAgenda, campos.get("hora")), idAgenda);
        } else if (estaVacio(idMedico) || estaVacio(idAgenda)) {
            html = VistaAgendasHtml.abrirAgenda(idMedico, idAgenda);
        } else {
            html = VistaAgendasHtml.detalle(idMedico, controlador.verAgenda(idMedico, idAgenda), idAgenda);
        }
        responder(intercambio, html);
    }

    /** Lee pares clave=valor de una query o de un cuerpo application/x-www-form-urlencoded. */
    static Map<String, String> leerCampos(String texto) {
        Map<String, String> campos = new HashMap<>();
        if (texto == null) {
            return campos;
        }
        for (String par : texto.split("&")) {
            if (par.isEmpty()) {
                continue;
            }
            String[] claveValor = par.split("=", 2);
            String clave = URLDecoder.decode(claveValor[0], StandardCharsets.UTF_8);
            String valor = claveValor.length > 1 ? URLDecoder.decode(claveValor[1], StandardCharsets.UTF_8) : "";
            campos.put(clave, valor);
        }
        return campos;
    }

    private static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private static void responder(HttpExchange intercambio, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        intercambio.sendResponseHeaders(200, bytes.length);
        try (OutputStream salida = intercambio.getResponseBody()) {
            salida.write(bytes);
        }
    }
}

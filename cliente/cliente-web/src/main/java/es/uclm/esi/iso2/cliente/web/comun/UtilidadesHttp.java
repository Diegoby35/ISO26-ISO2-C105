package es.uclm.esi.iso2.cliente.web.comun;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

/**
 * Utilidades HTTP comunes a todos los casos de uso del cliente web (D-17): leer los campos de una
 * petición y responder con una página HTML. Así ningún caso de uso las copia.
 */
public final class UtilidadesHttp {

    private UtilidadesHttp() {
    }

    /** True si la petición es un POST (una acción que cambia datos). */
    public static boolean esPost(HttpExchange intercambio) {
        return "POST".equals(intercambio.getRequestMethod());
    }

    /**
     * Campos de la petición: los del cuerpo urlencoded si es un POST, o los de la query si es un GET.
     */
    public static Map<String, String> leerCampos(HttpExchange intercambio) throws IOException {
        return esPost(intercambio)
                ? leerCampos(new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8))
                : leerCampos(intercambio.getRequestURI().getRawQuery());
    }

    /** Lee pares clave=valor de una query o de un cuerpo application/x-www-form-urlencoded. */
    public static Map<String, String> leerCampos(String texto) {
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

    /** True si el texto es null o solo tiene espacios. */
    public static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }

    /** Responde con la página HTML y el código 200. */
    public static void responder(HttpExchange intercambio, String html) throws IOException {
        responder(intercambio, 200, html);
    }

    /** Responde con la página HTML y el código indicado. */
    public static void responder(HttpExchange intercambio, int codigo, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        intercambio.sendResponseHeaders(codigo, bytes.length);
        try (OutputStream salida = intercambio.getResponseBody()) {
            salida.write(bytes);
        }
    }
}

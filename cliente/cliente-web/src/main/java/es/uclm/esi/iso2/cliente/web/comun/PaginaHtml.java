package es.uclm.esi.iso2.cliente.web.comun;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Piezas de HTML comunes a todas las vistas del cliente web (D-17): cabecera con los estilos, pie con
 * el enlace al inicio, campos de formulario, mensajes de error y escapado. Todo texto que viene de
 * fuera se escapa antes de insertarlo en la página.
 */
public final class PaginaHtml {

    /** Ruta de la página de inicio con el menú por actor. */
    public static final String RUTA_INICIO = "/";

    private static final String ESTILOS = "body{font-family:sans-serif;max-width:56rem;margin:2rem auto;padding:0 1rem}"
            + "nav{margin-bottom:1rem}"
            + "label,legend{display:block;margin-top:1rem}input,select,textarea{width:100%}"
            + "fieldset label{display:inline;margin-right:1rem}fieldset input{width:auto}"
            + "table{border-collapse:collapse;width:100%;margin-top:1rem}td,th{border:1px solid #ccc;padding:.3rem}"
            + "td form{display:flex;gap:.3rem;margin:0}td input,td select{width:auto}"
            + "tr.libre td:nth-child(2){color:#060}tr.bloqueado td:nth-child(2){color:#a60}"
            + "tr.ocupado td:nth-child(2){color:#666}"
            + "section{border-top:1px solid #ccc;margin-top:1.5rem}"
            + ".error{color:#a00}.aviso{color:#060}button{margin-top:1rem}td button{margin-top:0}";

    private PaginaHtml() {
    }

    /**
     * Inicio de la página con su título y el enlace al menú.
     *
     * @param titulo título ya escapado (si incluye datos externos, el llamante los escapa)
     */
    public static String cabecera(String titulo) {
        return "<!doctype html>\n<html lang=\"es\">\n<head>\n<meta charset=\"utf-8\">\n"
                + "<title>" + titulo + "</title>\n<style>" + ESTILOS + "</style>\n"
                + "</head>\n<body>\n<nav><a href=\"" + RUTA_INICIO + "\">Inicio</a></nav>\n"
                + "<h1>" + titulo + "</h1>\n";
    }

    /** Cierre de la página. */
    public static String pie() {
        return "</body>\n</html>\n";
    }

    /** Mensaje de error con su título; el mensaje se escapa. */
    public static String error(String titulo, String mensaje) {
        return "<p class=\"error\" role=\"alert\"><strong>" + titulo + ":</strong> " + escapar(mensaje) + "</p>\n";
    }

    /** Mensaje de confirmación de una operación; se escapa. */
    public static String aviso(String mensaje) {
        return "<p class=\"aviso\" role=\"status\">" + escapar(mensaje) + "</p>\n";
    }

    /** Campo de texto con su etiqueta y el valor ya rellenado. */
    public static String campo(String nombre, String etiqueta, String valor) {
        return campo(nombre, etiqueta, "text", valor);
    }

    /** Campo de un tipo concreto (text, datetime-local...) con su etiqueta y el valor ya rellenado. */
    public static String campo(String nombre, String etiqueta, String tipo, String valor) {
        return campoConId(nombre, nombre, etiqueta, tipo, valor);
    }

    /**
     * Campo con un id distinto de su nombre, para cuando la misma página tiene varios formularios con un
     * campo del mismo nombre (el id debe ser único en la página para que la etiqueta apunte al suyo).
     */
    public static String campoConId(String id, String nombre, String etiqueta, String tipo, String valor) {
        return "<label for=\"" + id + "\">" + etiqueta + "</label>\n"
                + "<input id=\"" + id + "\" name=\"" + nombre + "\" type=\"" + tipo + "\" value=\""
                + escapar(valor) + "\">\n";
    }

    /** Campo oculto, para reenviar un dato (por ejemplo, el usuario) con una acción. */
    public static String oculto(String nombre, String valor) {
        return "<input type=\"hidden\" name=\"" + nombre + "\" value=\"" + escapar(valor) + "\">";
    }

    /** Escapa los caracteres especiales de HTML; null se trata como texto vacío. */
    public static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(texto.length());
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Codifica un valor para una URL y lo escapa para un atributo HTML; null se trata como vacío. */
    public static String url(String texto) {
        return escapar(URLEncoder.encode(texto == null ? "" : texto, StandardCharsets.UTF_8));
    }
}

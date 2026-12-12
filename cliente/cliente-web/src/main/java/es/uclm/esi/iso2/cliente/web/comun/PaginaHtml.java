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

    /**
     * Reglas del cliente web adaptable (RNF-03): las cajas incluyen el borde en su ancho, el texto largo
     * se parte y cada tabla que no cabe se desplaza dentro de su propia caja (todas las tablas del cliente
     * son de datos, con cabeceras {@code th}, y necesitan filas y columnas para entenderse: es la excepción
     * del criterio 1.4.10 de WCAG 2.1; no se deben usar tablas para maquetar), así que la página nunca
     * se sale del ancho de la pantalla. En pantallas estrechas (hasta 48rem, 768 px) los márgenes se
     * reducen, los formularios de las filas pasan a ocupar varias líneas, los botones y los campos miden
     * al menos 44 px de alto para tocarlos con el dedo y las casillas y los botones de opción miden
     * 24 px, el mínimo del criterio 2.5.8 de WCAG 2.2 (a su tamaño normal, 13 px, cuesta acertar). Su
     * ancho lleva {@code !important} porque algunas vistas (CU20, CU32, CU36) les ponen {@code width:auto} en
     * línea para que no ocupen toda la fila en escritorio, y eso ganaría a esta regla.
     */
    private static final String ESTILOS_ADAPTABLES = "*,*::before,*::after{box-sizing:border-box}"
            + "body{overflow-wrap:break-word}img{max-width:100%;height:auto}"
            + "table{display:block;max-width:100%;overflow-x:auto}"
            + "@media (max-width:48rem){body{margin:1rem auto;padding:0 .75rem}"
            + "td form{flex-wrap:wrap}td input,td select{max-width:100%}"
            + "button,select,textarea,input:not([type=checkbox]):not([type=radio]):not([type=hidden]){min-height:2.75rem}"
            + "input[type=checkbox],input[type=radio]{width:1.5rem!important;height:1.5rem;vertical-align:middle}}";

    private static final String ESTILOS = "body{font-family:sans-serif;max-width:56rem;margin:2rem auto;padding:0 1rem}"
            + "nav{margin-bottom:1rem}"
            + "label,legend{display:block;margin-top:1rem}input,select,textarea{width:100%}"
            + "fieldset label{display:inline;margin-right:1rem}fieldset input{width:auto}"
            + "table{border-collapse:collapse;width:100%;margin-top:1rem}td,th{border:1px solid #ccc;padding:.3rem}"
            + "td form{display:flex;gap:.3rem;margin:0}td input,td select{width:auto}"
            + "tr.libre td:nth-child(2){color:#060}tr.bloqueado td:nth-child(2){color:#a60}"
            + "tr.ocupado td:nth-child(2){color:#666}"
            + "section{border-top:1px solid #ccc;margin-top:1.5rem}"
            + ".error{color:#a00}.aviso{color:#060}button{margin-top:1rem}td button{margin-top:0}"
            + ESTILOS_ADAPTABLES;

    /** Etiqueta para que los navegadores de móvil y tableta usen el ancho real de la pantalla. */
    static final String VIEWPORT = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">";

    private PaginaHtml() {
    }

    /**
     * Inicio de la página con su título y el enlace al menú.
     *
     * @param titulo título ya escapado (si incluye datos externos, el llamante los escapa)
     */
    public static String cabecera(String titulo) {
        return "<!doctype html>\n<html lang=\"es\">\n<head>\n<meta charset=\"utf-8\">\n" + VIEWPORT + "\n"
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

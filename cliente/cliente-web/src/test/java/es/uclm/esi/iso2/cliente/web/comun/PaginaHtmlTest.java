package es.uclm.esi.iso2.cliente.web.comun;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests de las piezas de HTML comunes del cliente web (D-17). */
@DisplayName("Cliente web - Piezas de HTML comunes")
class PaginaHtmlTest {

    @Test
    @DisplayName("ERR: escapa los caracteres especiales de HTML y trata null como vacío")
    void escapar() {
        assertAll(
                () -> assertEquals("&amp;&lt;&gt;&quot;&#39;a", PaginaHtml.escapar("&<>\"'a")),
                () -> assertEquals("", PaginaHtml.escapar(null)));
    }

    @Test
    @DisplayName("url codifica para la URL y escapa para el atributo; null es vacío")
    void url() {
        assertAll(
                () -> assertEquals("MED+1%26x", PaginaHtml.url("MED 1&x")),
                () -> assertEquals("", PaginaHtml.url(null)));
    }

    @Test
    @DisplayName("la cabecera es HTML en español con el título y el enlace al inicio; el pie la cierra")
    void cabeceraYPie() {
        // Ejecutar
        String html = PaginaHtml.cabecera("Título") + PaginaHtml.pie();
        // Comprobar
        assertAll(
                () -> assertTrue(html.startsWith("<!doctype html>\n<html lang=\"es\">")),
                () -> assertTrue(html.contains("<title>Título</title>")),
                () -> assertTrue(html.contains("<h1>Título</h1>")),
                () -> assertTrue(html.contains("<a href=\"/\">Inicio</a>")),
                () -> assertTrue(html.endsWith("</html>\n")));
    }

    @Test
    @DisplayName("RNF-03: la cabecera usa el ancho real del móvil y trae las reglas para pantallas estrechas")
    void cabeceraAdaptable() {
        // Ejecutar
        String html = PaginaHtml.cabecera("Título");
        // Comprobar: la etiqueta viewport va en el head, antes de los estilos; las tablas se desplazan
        // dentro de su caja en vez de ensanchar la página y hay reglas propias hasta 48rem (768 px)
        assertAll(
                () -> assertTrue(html.contains(
                        "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")),
                () -> assertTrue(html.indexOf("name=\"viewport\"") < html.indexOf("<style>")),
                () -> assertTrue(html.contains("box-sizing:border-box")),
                () -> assertTrue(html.contains(
                        "@media (max-width:48rem){")),
                () -> assertTrue(html.contains("table{display:block;max-width:100%;overflow-x:auto}")),
                () -> assertTrue(html.contains("min-height:2.75rem")),
                () -> assertTrue(html.contains(
                        "input[type=checkbox],input[type=radio]{width:1.5rem!important;height:1.5rem")));
    }

    @Test
    @DisplayName("los campos llevan etiqueta asociada y escapan su valor")
    void campos() {
        // Ejecutar
        String texto = PaginaHtml.campo("idPaciente", "Paciente", "\"PAC\"");
        String fecha = PaginaHtml.campo("fechaHora", "Fecha", "datetime-local", null);
        String conId = PaginaHtml.campoConId("idPaciente2", "idPaciente", "Paciente", "text", "");
        String oculto = PaginaHtml.oculto("idMedico", "<MED>");
        // Comprobar
        assertAll(
                () -> assertTrue(texto.contains("<label for=\"idPaciente\">Paciente</label>")),
                () -> assertTrue(texto.contains("value=\"&quot;PAC&quot;\"")),
                () -> assertTrue(fecha.contains("type=\"datetime-local\" value=\"\"")),
                () -> assertTrue(conId.contains("for=\"idPaciente2\"") && conId.contains("id=\"idPaciente2\" name=\"idPaciente\"")),
                () -> assertEquals("<input type=\"hidden\" name=\"idMedico\" value=\"&lt;MED&gt;\">", oculto));
    }

    @Test
    @DisplayName("ERR: el error y el aviso escapan el mensaje y se anuncian a los lectores de pantalla")
    void errorYAviso() {
        // Ejecutar
        String error = PaginaHtml.error("Sin permisos", "<script>x</script>");
        String aviso = PaginaHtml.aviso("Hecho <b>");
        // Comprobar
        assertAll(
                () -> assertTrue(error.contains("role=\"alert\"><strong>Sin permisos:</strong>")),
                () -> assertFalse(error.contains("<script>")),
                () -> assertTrue(aviso.contains("role=\"status\">Hecho &lt;b&gt;")));
    }
}

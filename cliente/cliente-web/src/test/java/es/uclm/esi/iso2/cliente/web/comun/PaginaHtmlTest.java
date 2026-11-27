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

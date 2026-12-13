package es.uclm.esi.iso2.cliente.web.paciente.encuestas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.paciente.encuestas.RespuestaEncuestas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.encuestas.PruebaEncuesta;
import es.uclm.esi.iso2.servidor.paciente.encuestas.ResultadoEncuestas;

/** Tests del HTML del CU09 con resultados construidos a mano. */
@DisplayName("CU09 cliente - Vista de las encuestas de satisfacción")
class VistaEncuestasHtmlTest {

    private static final LocalDateTime REALIZADA = LocalDateTime.of(2026, 12, 10, 13, 30);
    private static final LocalDateTime RESPONDIDA = LocalDateTime.of(2026, 12, 13, 10, 0);
    private static final String SCRIPT = "<script>alert(1)</script>";

    private static PruebaEncuesta porValorar(String id) {
        return new PruebaEncuesta(id, "Mamografía", REALIZADA, null, null, null);
    }

    private static String vista(List<PruebaEncuesta> pruebas) {
        return VistaEncuestasHtml.encuestas("PAC-3", RespuestaEncuestas.conEncuestas(
                new ResultadoEncuestas("PAC-3", pruebas)), null, null, null, null);
    }

    @Nested
    @DisplayName("CA1 y CA2 - Formulario de cada prueba por valorar")
    class Formulario {

        @Test
        @DisplayName("CE: cada prueba por valorar tiene su formulario con cinco puntuaciones y comentario, con ids únicos")
        void formularios() {
            // Ejecutar
            String html = vista(List.of(porValorar("P-1"), porValorar("P-2")));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<h3>Mamografía, realizada el 10/12/2026</h3>")),
                    () -> assertTrue(html.contains("<form method=\"post\" action=\"/encuestas/responder\">")),
                    () -> assertTrue(html.contains("<input type=\"hidden\" name=\"idPrueba\" value=\"P-2\">")),
                    () -> assertTrue(html.contains("id=\"puntuacion-1-1\" name=\"puntuacion\" value=\"1\"")),
                    () -> assertTrue(html.contains("id=\"puntuacion-2-5\" name=\"puntuacion\" value=\"5\"")),
                    () -> assertTrue(html.contains("<label for=\"puntuacion-1-5\">5</label>")),
                    () -> assertTrue(html.contains("<label for=\"comentario-2\">")),
                    () -> assertTrue(html.contains("Pruebas por valorar (2)")),
                    () -> assertTrue(html.contains("Todavía no ha valorado ninguna prueba.")));
        }

        @Test
        @DisplayName("VL: sin pruebas por valorar lo dice y no hay formularios")
        void sinPruebas() {
            // Ejecutar
            String html = vista(List.of());
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("No tiene pruebas por valorar.")),
                    () -> assertFalse(html.contains("<form method=\"post\"")));
        }

        @Test
        @DisplayName("CE: el enlace lleva al paciente codificado en la URL")
        void enlace() {
            // Ejecutar y comprobar
            assertEquals("/encuestas?idPaciente=PAC+3", VistaEncuestasHtml.enlaceEncuestas("PAC 3"));
        }
    }

    @Nested
    @DisplayName("CA3 - Pruebas ya valoradas")
    class Valoradas {

        @Test
        @DisplayName("CE: una prueba valorada sale en la tabla con su puntuación, comentario y fecha, sin formulario")
        void valorada() {
            // Preparar
            PruebaEncuesta valorada = new PruebaEncuesta("P-1", "Ecografía abdominal", REALIZADA, 4, "Bien", RESPONDIDA);
            PruebaEncuesta sinComentario = new PruebaEncuesta("P-2", "Mamografía", REALIZADA, 2, null, RESPONDIDA);
            // Ejecutar
            String html = vista(List.of(valorada, sinComentario));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<td>Ecografía abdominal</td><td>10/12/2026</td><td>4 de 5</td>"
                            + "<td>Bien</td><td>13/12/2026</td>")),
                    () -> assertTrue(html.contains("<td>2 de 5</td><td>-</td>")),
                    () -> assertFalse(html.contains("name=\"idPrueba\"")));
        }
    }

    @Nested
    @DisplayName("Errores y seguridad")
    class Errores {

        @Test
        @DisplayName("ERR: sin permisos solo muestra el error y el enlace al acceso; otro error, el acceso")
        void erroresAlConsultar() {
            // Ejecutar
            String permisos = VistaEncuestasHtml.encuestas("MED-1",
                    RespuestaEncuestas.error(TipoError.PERMISOS, "No es paciente"), null, null, null, null);
            String otro = VistaEncuestasHtml.encuestas("PAC-3",
                    RespuestaEncuestas.error(TipoError.VALIDACION, "Raro"), null, null, null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(permisos.contains("Volver al acceso")),
                    () -> assertFalse(permisos.contains("name=\"idPaciente\"")),
                    () -> assertTrue(otro.contains("Revise los datos")),
                    () -> assertTrue(otro.contains("name=\"idPaciente\"")));
        }

        @Test
        @DisplayName("ERR: el error al valorar sale encima y conserva el comentario solo en su prueba; el aviso, si lo hay")
        void errorAlValorar() {
            // Preparar
            RespuestaEncuestas encuestas = RespuestaEncuestas.conEncuestas(
                    new ResultadoEncuestas("PAC-3", List.of(porValorar("P-1"), porValorar("P-2"))));
            // Ejecutar
            String html = VistaEncuestasHtml.encuestas("PAC-3", encuestas, " ",
                    RespuestaEncuestas.error(TipoError.CONFLICTO, "Ya valorada"), "P-2", "Escrito");
            String conAviso = VistaEncuestasHtml.encuestas("PAC-3", encuestas, "Gracias", encuestas, null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<strong>No se puede realizar la operación:</strong> Ya valorada")),
                    () -> assertTrue(html.contains("id=\"comentario-2\" name=\"comentario\" rows=\"3\">Escrito</textarea>")),
                    () -> assertTrue(html.contains("id=\"comentario-1\" name=\"comentario\" rows=\"3\"></textarea>")),
                    () -> assertFalse(html.contains("class=\"aviso\"")),
                    () -> assertTrue(conAviso.contains("<p class=\"aviso\" role=\"status\">Gracias</p>")),
                    () -> assertFalse(conAviso.contains("class=\"error\"")));
        }

        @Test
        @DisplayName("ERR: los datos externos se escapan (paciente, tipo de prueba, identificador y comentario)")
        void escapa() {
            // Preparar
            PruebaEncuesta maliciosa = new PruebaEncuesta(SCRIPT, SCRIPT, REALIZADA, null, null, null);
            PruebaEncuesta valorada = new PruebaEncuesta("P-2", SCRIPT, REALIZADA, 3, SCRIPT, RESPONDIDA);
            // Ejecutar
            String html = VistaEncuestasHtml.encuestas(SCRIPT, RespuestaEncuestas.conEncuestas(
                    new ResultadoEncuestas(SCRIPT, List.of(maliciosa, valorada))), null, null, SCRIPT, SCRIPT);
            // Comprobar
            assertAll(
                    () -> assertFalse(html.contains(SCRIPT)),
                    () -> assertTrue(html.contains("&lt;script&gt;")));
        }
    }
}

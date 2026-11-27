package es.uclm.esi.iso2.cliente.web.comun;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests de las utilidades HTTP comunes del cliente web (D-17). */
@DisplayName("Cliente web - Utilidades HTTP comunes")
class UtilidadesHttpTest {

    @Nested
    @DisplayName("Lectura de campos")
    class LeerCampos {

        @Test
        @DisplayName("decodifica acentos y espacios, conserva los vacíos y acepta claves sin '='")
        void desdeTexto() {
            // Ejecutar
            Map<String, String> campos = UtilidadesHttp.leerCampos("idMedico=MED-1&motivo=Aver%C3%ADa+equipo&vacio=&&solo");
            // Comprobar
            assertAll(
                    () -> assertEquals(4, campos.size()),
                    () -> assertEquals("MED-1", campos.get("idMedico")),
                    () -> assertEquals("Avería equipo", campos.get("motivo")),
                    () -> assertEquals("", campos.get("vacio")),
                    () -> assertEquals("", campos.get("solo")));
        }

        @Test
        @DisplayName("ERR: un texto nulo o vacío no tiene campos")
        void nuloOVacio() {
            assertAll(
                    () -> assertTrue(UtilidadesHttp.leerCampos((String) null).isEmpty()),
                    () -> assertTrue(UtilidadesHttp.leerCampos("").isEmpty()));
        }

        @Test
        @DisplayName("un GET lee la query y un POST lee el cuerpo")
        void segunMetodo() throws IOException {
            // Preparar
            IntercambioFalso get = IntercambioFalso.get("/x?a=1");
            IntercambioFalso post = IntercambioFalso.post("/x?a=1", "b=2");
            // Ejecutar
            Map<String, String> deGet = UtilidadesHttp.leerCampos(get);
            Map<String, String> dePost = UtilidadesHttp.leerCampos(post);
            // Comprobar
            assertAll(
                    () -> assertFalse(UtilidadesHttp.esPost(get)),
                    () -> assertTrue(UtilidadesHttp.esPost(post)),
                    () -> assertEquals(Map.of("a", "1"), deGet),
                    () -> assertEquals(Map.of("b", "2"), dePost));
        }

        @Test
        @DisplayName("un GET sin query no tiene campos")
        void getSinQuery() throws IOException {
            assertTrue(UtilidadesHttp.leerCampos(IntercambioFalso.get("/x")).isEmpty());
        }
    }

    @Test
    @DisplayName("CE/VL: estaVacio es cierto para null, vacío y espacios y falso con texto")
    void estaVacio() {
        assertAll(
                () -> assertTrue(UtilidadesHttp.estaVacio(null)),
                () -> assertTrue(UtilidadesHttp.estaVacio("")),
                () -> assertTrue(UtilidadesHttp.estaVacio("  ")),
                () -> assertFalse(UtilidadesHttp.estaVacio(" a ")));
    }

    @Test
    @DisplayName("responder envía el HTML en UTF-8 con su código y tipo de contenido")
    void responder() throws IOException {
        // Preparar
        IntercambioFalso correcto = IntercambioFalso.get("/");
        IntercambioFalso noEncontrado = IntercambioFalso.get("/");
        // Ejecutar
        UtilidadesHttp.responder(correcto, "<p>Añadir</p>");
        UtilidadesHttp.responder(noEncontrado, 404, "<p>No</p>");
        // Comprobar
        assertAll(
                () -> assertEquals(200, correcto.getResponseCode()),
                () -> assertEquals("text/html; charset=utf-8", correcto.getResponseHeaders().getFirst("Content-Type")),
                () -> assertEquals("<p>Añadir</p>", correcto.html()),
                () -> assertEquals(404, noEncontrado.getResponseCode()));
    }
}

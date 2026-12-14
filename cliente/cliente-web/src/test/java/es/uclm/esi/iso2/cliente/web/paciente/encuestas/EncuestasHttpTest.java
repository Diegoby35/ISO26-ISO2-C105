package es.uclm.esi.iso2.cliente.web.paciente.encuestas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.encuestas.EncuestaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.encuestas.FabricaEncuestaSatisfaccion;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests de la atención de peticiones HTTP del CU09, con el {@code HttpExchange} falso común y el servicio real de
 * la fábrica con una fecha fija (13/12/2026 10:00): la mamografía del 10/12 está por valorar y la ecografía del
 * 18/11 ya está valorada.
 */
@DisplayName("CU09 cliente - Atención de peticiones HTTP de las encuestas de satisfacción")
class EncuestasHttpTest {

    private static final String PACIENTE = FabricaEncuestaSatisfaccion.PACIENTE_EJEMPLO;
    private static final String POR_VALORAR = FabricaEncuestaSatisfaccion.PRUEBA_POR_VALORAR;
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 13).atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final EncuestasControlador controlador = new EncuestasControlador(
            FabricaEncuestaSatisfaccion.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                    new SolicitudRepositoryEnMemoria(), new RealizacionRepositoryEnMemoria(),
                    new EncuestaRepositoryEnMemoria(), FabricaHistorialPruebas.registroPacientesDeEjemplo(),
                    CatalogoPruebasEnMemoria.conDatosDeEjemplo(), RELOJ));

    private String atender(IntercambioFalso intercambio) throws IOException {
        EncuestasHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    private String get(String uri) throws IOException {
        return atender(IntercambioFalso.get(uri));
    }

    private String post(String cuerpo) throws IOException {
        return atender(IntercambioFalso.post(EncuestasHttp.RUTA_RESPONDER, cuerpo));
    }

    @Nested
    @DisplayName("CA1 - Solo las pruebas realizadas")
    class Realizadas {

        @Test
        @DisplayName("GET sin paciente muestra el acceso; con paciente, sus pruebas por valorar y las ya valoradas")
        void accesoYListado() throws IOException {
            // Ejecutar
            String acceso = get(EncuestasHttp.RUTA_ENCUESTAS);
            String listado = get(VistaEncuestasHtml.enlaceEncuestas(PACIENTE));
            // Comprobar
            assertAll(
                    () -> assertTrue(acceso.contains("Ver mis pruebas")),
                    () -> assertTrue(listado.contains("Pruebas por valorar (1)")),
                    () -> assertTrue(listado.contains("Mamografía, realizada el 10/12/2026")),
                    () -> assertTrue(listado.contains("name=\"idPrueba\" value=\"" + POR_VALORAR + "\"")),
                    () -> assertTrue(listado.contains("Pruebas ya valoradas (1)")),
                    () -> assertFalse(listado.contains(FabricaEncuestaSatisfaccion.CONSULTA_REALIZADA)),
                    () -> assertFalse(listado.contains(FabricaEncuestaSatisfaccion.PRUEBA_PROGRAMADA)));
        }
    }

    @Nested
    @DisplayName("CA2 y CA3 - Valorar una vez")
    class Valorar {

        @Test
        @DisplayName("POST registra la puntuación y el comentario, avisa y la prueba pasa a valoradas")
        void valora() throws IOException {
            // Ejecutar
            String html = post("idPaciente=" + PACIENTE + "&idPrueba=" + POR_VALORAR + "&puntuacion=5&comentario=Muy+bien");
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Gracias por su valoración")),
                    () -> assertTrue(html.contains("Pruebas por valorar (0)")),
                    () -> assertTrue(html.contains("No tiene pruebas por valorar.")),
                    () -> assertTrue(html.contains("<td>Mamografía</td><td>10/12/2026</td><td>5 de 5</td>"
                            + "<td>Muy bien</td><td>13/12/2026</td>")));
        }

        @Test
        @DisplayName("ERR: valorar otra vez una prueba ya valorada da el conflicto")
        void yaValorada() throws IOException {
            // Ejecutar
            String html = post("idPaciente=" + PACIENTE + "&idPrueba=" + FabricaEncuestaSatisfaccion.PRUEBA_VALORADA
                    + "&puntuacion=1");
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("No se puede realizar la operación")),
                    () -> assertTrue(html.contains("solo se admite una respuesta por prueba")));
        }
    }

    @Nested
    @DisplayName("Errores")
    class Errores {

        @Test
        @DisplayName("ERR: POST sin puntuación vuelve con el error y con el comentario escrito en esa prueba")
        void sinPuntuacion() throws IOException {
            // Ejecutar
            String html = post("idPaciente=" + PACIENTE + "&idPrueba=" + POR_VALORAR + "&comentario=Me+gust%C3%B3");
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise los datos")),
                    () -> assertTrue(html.contains("Puntúe la prueba de 1 a 5.")),
                    () -> assertTrue(html.contains("rows=\"3\">Me gustó</textarea>")));
        }

        @Test
        @DisplayName("ERR: POST de una prueba ajena da el error de permisos; un GET a la ruta de responder no registra")
        void ajenaYGet() throws IOException {
            // Ejecutar
            String ajena = post("idPaciente=" + PACIENTE + "&idPrueba="
                    + FabricaEncuestaSatisfaccion.PRUEBA_DE_OTRO_PACIENTE + "&puntuacion=3");
            String getResponder = get(EncuestasHttp.RUTA_RESPONDER + "?idPaciente=" + PACIENTE + "&idPrueba="
                    + POR_VALORAR + "&puntuacion=3");
            // Comprobar
            assertAll(
                    () -> assertTrue(ajena.contains("Sin permisos")),
                    () -> assertTrue(ajena.contains("Pruebas por valorar (1)")),
                    () -> assertFalse(getResponder.contains("Gracias")),
                    () -> assertTrue(getResponder.contains("Pruebas por valorar (1)")));
        }

        @Test
        @DisplayName("ERR: un usuario que no es paciente ve el error de permisos y el enlace al acceso")
        void noPaciente() throws IOException {
            // Ejecutar
            String html = get(EncuestasHttp.RUTA_ENCUESTAS + "?idPaciente=MED-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos")),
                    () -> assertTrue(html.contains("Volver al acceso")));
        }
    }
}

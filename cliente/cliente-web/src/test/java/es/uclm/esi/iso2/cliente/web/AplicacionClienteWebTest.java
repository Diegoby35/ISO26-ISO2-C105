package es.uclm.esi.iso2.cliente.web;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpPrincipal;
import com.sun.net.httpserver.HttpServer;

import es.uclm.esi.iso2.cliente.web.medico.solicitudes.SolicitudPruebaControlador;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaSolicitudPruebas;

/**
 * Tests del arranque del cliente web (CU11). Las peticiones se simulan con un HttpExchange
 * falso escrito a mano; solo dos tests levantan el servidor del JDK en un puerto libre de localhost.
 */
@DisplayName("CU11 cliente - Arranque y atención de peticiones HTTP")
class AplicacionClienteWebTest {

    private final SolicitudPruebaControlador controlador =
            new SolicitudPruebaControlador(FabricaSolicitudPruebas.crearConDatosDeEjemplo());

    /** Doble de HttpExchange: guarda la petición simulada y captura la respuesta. */
    private static final class IntercambioFalso extends HttpExchange {
        private final String metodo;
        private final InputStream cuerpoPeticion;
        private final Headers cabecerasRespuesta = new Headers();
        private final ByteArrayOutputStream cuerpoRespuesta = new ByteArrayOutputStream();
        private int codigo = -1;

        IntercambioFalso(String metodo, String cuerpo) {
            this.metodo = metodo;
            this.cuerpoPeticion = new ByteArrayInputStream(cuerpo.getBytes(StandardCharsets.UTF_8));
        }

        String html() {
            return cuerpoRespuesta.toString(StandardCharsets.UTF_8);
        }

        @Override public Headers getRequestHeaders() { return new Headers(); }
        @Override public Headers getResponseHeaders() { return cabecerasRespuesta; }
        @Override public URI getRequestURI() { return URI.create(AplicacionClienteWeb.RUTA_SOLICITUDES); }
        @Override public String getRequestMethod() { return metodo; }
        @Override public HttpContext getHttpContext() { return null; }
        @Override public void close() { }
        @Override public InputStream getRequestBody() { return cuerpoPeticion; }
        @Override public OutputStream getResponseBody() { return cuerpoRespuesta; }
        @Override public void sendResponseHeaders(int rCode, long responseLength) { codigo = rCode; }
        @Override public InetSocketAddress getRemoteAddress() { return null; }
        @Override public int getResponseCode() { return codigo; }
        @Override public InetSocketAddress getLocalAddress() { return null; }
        @Override public String getProtocol() { return "HTTP/1.1"; }
        @Override public Object getAttribute(String name) { return null; }
        @Override public void setAttribute(String name, Object value) { }
        @Override public void setStreams(InputStream i, OutputStream o) { }
        @Override public HttpPrincipal getPrincipal() { return null; }
    }

    @Nested
    @DisplayName("Puerto de arranque")
    class Puerto {

        @Test
        @DisplayName("sin argumentos usa el puerto por defecto")
        void porDefecto() {
            // Preparar
            String[] args = {};
            // Ejecutar
            int puerto = AplicacionClienteWeb.puerto(args);
            // Comprobar
            assertEquals(AplicacionClienteWeb.PUERTO_POR_DEFECTO, puerto);
        }

        @Test
        @DisplayName("el primer argumento indica el puerto")
        void indicadoEnArgumento() {
            assertEquals(9090, AplicacionClienteWeb.puerto(new String[] {"9090"}));
        }

        @Test
        @DisplayName("un puerto no numérico se rechaza")
        void noNumerico() {
            assertThrows(NumberFormatException.class, () -> AplicacionClienteWeb.puerto(new String[] {"abc"}));
        }
    }

    @Nested
    @DisplayName("Atención de peticiones (HttpExchange falso)")
    class Atender {

        @Test
        @DisplayName("GET devuelve el formulario en HTML con código 200")
        void getDevuelveFormulario() throws IOException {
            // Preparar
            IntercambioFalso intercambio = new IntercambioFalso("GET", "");
            // Ejecutar
            AplicacionClienteWeb.atender(intercambio, controlador);
            // Comprobar
            assertAll(
                    () -> assertEquals(200, intercambio.getResponseCode()),
                    () -> assertEquals("text/html; charset=utf-8",
                            intercambio.getResponseHeaders().getFirst("Content-Type")),
                    () -> assertTrue(intercambio.html().contains("<form method=\"post\" action=\"/solicitudes\">")),
                    () -> assertTrue(intercambio.html().contains("RX-TORAX")));
        }

        @Test
        @DisplayName("POST con datos válidos registra la solicitud y muestra la confirmación")
        void postValidoConfirma() throws IOException {
            // Preparar
            IntercambioFalso intercambio = new IntercambioFalso("POST",
                    "idMedico=MED-1&idPaciente=PAC-1&codigoTipoPrueba=RX-TORAX"
                            + "&indicacionClinica=Tos&justificacion=Descartar+neumon%C3%ADa&prioridad=URGENTE");
            // Ejecutar
            AplicacionClienteWeb.atender(intercambio, controlador);
            // Comprobar
            assertAll(
                    () -> assertEquals(200, intercambio.getResponseCode()),
                    () -> assertTrue(intercambio.html().contains("Solicitud registrada")),
                    () -> assertTrue(intercambio.html().contains("PENDIENTE")));
        }

        @Test
        @DisplayName("POST de un paciente de otro médico vuelve al formulario con error de permisos")
        void postSinPermisosMuestraError() throws IOException {
            // Preparar
            IntercambioFalso intercambio = new IntercambioFalso("POST",
                    "idMedico=MED-1&idPaciente=PAC-2&codigoTipoPrueba=RX-TORAX"
                            + "&indicacionClinica=Tos&justificacion=Control&prioridad=ORDINARIA");
            // Ejecutar
            AplicacionClienteWeb.atender(intercambio, controlador);
            // Comprobar
            assertAll(
                    () -> assertTrue(intercambio.html().contains("Sin permisos")),
                    () -> assertTrue(intercambio.html().contains("<form")));
        }
    }

    @Nested
    @DisplayName("Lectura del formulario urlencoded")
    class LeerFormulario {

        @Test
        @DisplayName("decodifica acentos y espacios y conserva los campos vacíos")
        void acentosYVacios() throws IOException {
            // Preparar
            String cuerpo = "idMedico=MED-1&indicacionClinica=Dolor+tor%C3%A1cico&justificacion=&prioridad=URGENTE";
            // Ejecutar
            Map<String, String> campos = AplicacionClienteWeb.leerFormulario(
                    new ByteArrayInputStream(cuerpo.getBytes(StandardCharsets.UTF_8)));
            // Comprobar
            assertAll(
                    () -> assertEquals("MED-1", campos.get("idMedico")),
                    () -> assertEquals("Dolor torácico", campos.get("indicacionClinica")),
                    () -> assertEquals("", campos.get("justificacion")),
                    () -> assertEquals("URGENTE", campos.get("prioridad")));
        }

        @Test
        @DisplayName("ignora pares vacíos y acepta claves sin '='")
        void paresVaciosYSinIgual() throws IOException {
            Map<String, String> campos = AplicacionClienteWeb.leerFormulario(
                    new ByteArrayInputStream("&&idPaciente&prioridad=URGENTE".getBytes(StandardCharsets.UTF_8)));

            assertAll(
                    () -> assertEquals(2, campos.size()),
                    () -> assertEquals("", campos.get("idPaciente")));
        }

        @Test
        @DisplayName("un cuerpo vacío no tiene campos")
        void cuerpoVacio() throws IOException {
            assertTrue(AplicacionClienteWeb.leerFormulario(new ByteArrayInputStream(new byte[0])).isEmpty());
        }
    }

    @Nested
    @DisplayName("Arranque del servidor HTTP en un puerto libre")
    class Arranque {

        private HttpServer servidor;

        @AfterEach
        void parar() {
            if (servidor != null) {
                servidor.stop(0);
            }
            AplicacionClienteWeb.detener();
        }

        @Test
        @DisplayName("iniciar publica el formulario en /solicitudes")
        void iniciarSirveElFormulario() throws IOException, InterruptedException {
            // Preparar
            servidor = AplicacionClienteWeb.iniciar(0, controlador);
            URI uri = URI.create("http://localhost:" + servidor.getAddress().getPort()
                    + AplicacionClienteWeb.RUTA_SOLICITUDES);
            // Ejecutar
            HttpResponse<String> respuesta = HttpClient.newHttpClient()
                    .send(HttpRequest.newBuilder(uri).GET().build(), HttpResponse.BodyHandlers.ofString());
            // Comprobar
            assertAll(
                    () -> assertEquals(200, respuesta.statusCode()),
                    () -> assertTrue(respuesta.body().contains("Solicitar prueba diagnóstica")));
        }

        @Test
        @DisplayName("main arranca en el puerto indicado y detener lo para")
        void mainArrancaYSePara() {
            assertAll(
                    () -> AplicacionClienteWeb.main(new String[] {"0"}),
                    AplicacionClienteWeb::detener,
                    // Una segunda llamada sin servidor en marcha no hace nada
                    AplicacionClienteWeb::detener);
        }
    }
}

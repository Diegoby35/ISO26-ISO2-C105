package es.uclm.esi.iso2.cliente.web.medico.agendas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpPrincipal;

import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.medico.agendas.FabricaGestionAgendas;

/**
 * Tests de la atención de peticiones HTTP del CU16. Las peticiones se simulan con un HttpExchange
 * falso escrito a mano, como en los tests de AplicacionClienteWeb; el servicio es el de la fábrica
 * con datos de ejemplo y una fecha fija.
 */
@DisplayName("CU16 cliente - Atención de peticiones HTTP de agendas")
class AgendasHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 16).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final AgendasControlador controlador = new AgendasControlador(FabricaGestionAgendas
            .crearConDatosDeEjemplo(new AgendaRepositoryEnMemoria(), new CitaRepositoryEnMemoria(), RELOJ));

    /** Doble de HttpExchange: guarda la petición simulada y captura la respuesta. */
    private static final class IntercambioFalso extends HttpExchange {
        private final String metodo;
        private final URI uri;
        private final InputStream cuerpoPeticion;
        private final Headers cabecerasRespuesta = new Headers();
        private final ByteArrayOutputStream cuerpoRespuesta = new ByteArrayOutputStream();
        private int codigo = -1;

        IntercambioFalso(String metodo, String uri, String cuerpo) {
            this.metodo = metodo;
            this.uri = URI.create(uri);
            this.cuerpoPeticion = new ByteArrayInputStream(cuerpo.getBytes(StandardCharsets.UTF_8));
        }

        String html() {
            return cuerpoRespuesta.toString(StandardCharsets.UTF_8);
        }

        @Override public Headers getRequestHeaders() { return new Headers(); }
        @Override public Headers getResponseHeaders() { return cabecerasRespuesta; }
        @Override public URI getRequestURI() { return uri; }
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

    private IntercambioFalso atender(String metodo, String uri, String cuerpo) throws IOException {
        IntercambioFalso intercambio = new IntercambioFalso(metodo, uri, cuerpo);
        AgendasHttp.atender(intercambio, controlador);
        return intercambio;
    }

    @Test
    @DisplayName("GET sin agenda muestra el formulario para abrirla")
    void getSinAgenda() throws IOException {
        // Ejecutar
        IntercambioFalso intercambio = atender("GET", "/agendas", "");
        // Comprobar
        assertAll(
                () -> assertEquals(200, intercambio.getResponseCode()),
                () -> assertEquals("text/html; charset=utf-8", intercambio.getResponseHeaders().getFirst("Content-Type")),
                () -> assertTrue(intercambio.html().contains("Abrir agenda")));
    }

    @Test
    @DisplayName("GET con médico y agenda muestra el detalle con el hueco ocupado")
    void getConAgenda() throws IOException {
        // Ejecutar
        String html = atender("GET", "/agendas?idMedico=MED-1&idAgenda=AG-RX-1", "").html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Agenda AG-RX-1")),
                () -> assertTrue(html.contains("OCUPADO")),
                () -> assertTrue(html.contains("Huecos libres: 7 / 8")));
    }

    @Test
    @DisplayName("POST a /bloquear y /desbloquear cambian el hueco y muestran la agenda")
    void bloquearYDesbloquear() throws IOException {
        // Ejecutar
        String bloqueada = atender("POST", "/agendas/bloquear",
                "idMedico=MED-1&idAgenda=AG-RX-1&hora=09:00&motivo=Aver%C3%ADa").html();
        String desbloqueada = atender("POST", "/agendas/desbloquear",
                "idMedico=MED-1&idAgenda=AG-RX-1&hora=09:00").html();
        // Comprobar
        assertAll(
                () -> assertTrue(bloqueada.contains("BLOQUEADO</td><td>Avería")),
                () -> assertTrue(desbloqueada.contains("Huecos libres: 7 / 8")));
    }

    @Test
    @DisplayName("ERR: los errores del servidor se muestran en la página")
    void errores() throws IOException {
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(atender("GET", "/agendas?idMedico=ADM-1&idAgenda=AG-RX-1", "").html()
                        .contains("Sin permisos")),
                () -> assertTrue(atender("POST", "/agendas/bloquear",
                        "idMedico=MED-1&idAgenda=AG-RX-1&hora=09:30&motivo=x").html()
                        .contains("No se puede realizar la operación")));
    }

    @Test
    @DisplayName("Lee los campos de una query o de un formulario codificado")
    void leerCampos() {
        // Ejecutar
        Map<String, String> campos = AgendasHttp.leerCampos("idMedico=MED-1&motivo=Aver%C3%ADa+equipo&vacio=&&solo");
        // Comprobar
        assertAll(
                () -> assertEquals("MED-1", campos.get("idMedico")),
                () -> assertEquals("Avería equipo", campos.get("motivo")),
                () -> assertEquals("", campos.get("vacio")),
                () -> assertEquals("", campos.get("solo")),
                () -> assertTrue(AgendasHttp.leerCampos(null).isEmpty()));
    }
}

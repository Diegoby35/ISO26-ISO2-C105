package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpPrincipal;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientesAdmin;

@DisplayName("CU23 cliente - Atención HTTP de pacientes")
class PacientesHttpTest {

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
        @Override public void setStreams(InputStream input, OutputStream output) { }
        @Override public HttpPrincipal getPrincipal() { return null; }
    }

    private final PacientesControlador controlador = new PacientesControlador(
            FabricaGestionPacientesAdmin.crear(FabricaGestionPacientesAdmin.crearRepositorioConDatosDeEjemplo()));

    private IntercambioFalso atender(String metodo, String uri, String cuerpo) throws IOException {
        IntercambioFalso intercambio = new IntercambioFalso(metodo, uri, cuerpo);
        PacientesHttp.atender(intercambio, controlador);
        return intercambio;
    }

    @Test
    @DisplayName("GET con credencial administrativa lista los pacientes")
    void getListado() throws IOException {
        // Ejecutar
        IntercambioFalso intercambio = atender("GET", "/pacientes?idUsuarioAdmin=ADM-1", "");

        // Comprobar
        assertAll(
                () -> assertEquals(200, intercambio.getResponseCode()),
                () -> assertEquals("text/html; charset=utf-8",
                        intercambio.getResponseHeaders().getFirst("Content-Type")),
                () -> assertTrue(intercambio.html().contains("PAC-1")),
                () -> assertTrue(intercambio.html().contains("Dar de alta")));
    }

    @Test
    @DisplayName("GET inicial solicita la credencial administrativa simulada")
    void getInicial() throws IOException {
        // Ejecutar
        IntercambioFalso intercambio = atender("GET", "/pacientes", "");

        // Comprobar
        assertAll(
                () -> assertEquals(200, intercambio.getResponseCode()),
                () -> assertTrue(intercambio.html().contains("Consultar pacientes")),
                () -> assertTrue(intercambio.html().contains("idUsuarioAdmin")));
    }

    @Test
    @DisplayName("POST da de alta un paciente y presenta la confirmación")
    void postAlta() throws IOException {
        // Ejecutar
        IntercambioFalso intercambio = atender("POST", "/pacientes/alta",
                "idUsuarioAdmin=ADM-1&documentoIdentidad=00000003A&nombre=Eva&apellidos=Nueva"
                        + "&fechaNacimiento=2000-01-02&telefono=&correo=");

        // Comprobar
        assertAll(
                () -> assertEquals(200, intercambio.getResponseCode()),
                () -> assertTrue(intercambio.html().contains("Paciente dado de alta correctamente.")),
                () -> assertTrue(intercambio.html().contains("00000003A")));
    }

    @Test
    @DisplayName("GET de edición y POST de modificación muestran el dato actualizado")
    void editarYModificar() throws IOException {
        // Preparar
        String alta = atender("POST", "/pacientes/alta",
                "idUsuarioAdmin=ADM-1&documentoIdentidad=00000003A&nombre=Eva&apellidos=Nueva"
                        + "&fechaNacimiento=2000-01-02&telefono=&correo=").html();
        String idPaciente = alta.substring(alta.indexOf("PAC-"), alta.indexOf("PAC-") + 12);

        // Ejecutar
        IntercambioFalso edicion = atender("GET",
                "/pacientes/editar?idUsuarioAdmin=ADM-1&idPaciente=" + idPaciente, "");
        IntercambioFalso modificacion = atender("POST", "/pacientes/modificar",
                "idUsuarioAdmin=ADM-1&idPaciente=" + idPaciente
                        + "&documentoIdentidad=00000003A&nombre=Eva+Mar%C3%ADa&apellidos=Nueva"
                        + "&fechaNacimiento=2000-01-02&telefono=&correo=");

        // Comprobar
        assertAll(
                () -> assertTrue(edicion.html().contains("Modificar ficha de paciente")),
                () -> assertTrue(modificacion.html().contains("Ficha de paciente modificada correctamente.")),
                () -> assertTrue(modificacion.html().contains("Eva María")));
    }

    @Test
    @DisplayName("Un usuario sin credencial recibe un error de permisos y métodos no admitidos reciben 405")
    void permisosYMetodoNoAdmitido() throws IOException {
        // Ejecutar
        IntercambioFalso sinPermiso = atender("GET", "/pacientes?idUsuarioAdmin=MED-1", "");
        IntercambioFalso metodoNoAdmitido = atender("PUT", "/pacientes", "");

        // Comprobar
        assertAll(
                () -> assertTrue(sinPermiso.html().contains("Sin permisos")),
                () -> assertEquals(405, metodoNoAdmitido.getResponseCode()));
    }
}

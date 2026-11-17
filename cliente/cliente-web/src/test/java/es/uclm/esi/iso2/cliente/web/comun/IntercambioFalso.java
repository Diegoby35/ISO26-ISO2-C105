package es.uclm.esi.iso2.cliente.web.comun;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpPrincipal;

/**
 * Doble de {@link HttpExchange} escrito a mano y compartido por los tests de todos los casos de uso:
 * guarda la petición simulada (método, URI y cuerpo) y captura la respuesta (código, cabeceras y HTML).
 */
public final class IntercambioFalso extends HttpExchange {

    private final String metodo;
    private final URI uri;
    private final InputStream cuerpoPeticion;
    private final Headers cabecerasRespuesta = new Headers();
    private final ByteArrayOutputStream cuerpoRespuesta = new ByteArrayOutputStream();
    private int codigo = -1;

    public IntercambioFalso(String metodo, String uri, String cuerpo) {
        this.metodo = metodo;
        this.uri = URI.create(uri);
        this.cuerpoPeticion = new ByteArrayInputStream(cuerpo.getBytes(StandardCharsets.UTF_8));
    }

    public static IntercambioFalso get(String uri) {
        return new IntercambioFalso("GET", uri, "");
    }

    public static IntercambioFalso post(String uri, String cuerpo) {
        return new IntercambioFalso("POST", uri, cuerpo);
    }

    /** HTML de la respuesta. */
    public String html() {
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

package es.uclm.esi.iso2.cliente.web.cu11;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import es.uclm.esi.iso2.servidor.cu11.FabricaSolicitudPruebas;

/**
 * Arranca el cliente web del CU11 con el servidor HTTP que trae el JDK (sin dependencias).
 * El servicio se obtiene de la fábrica del servidor: la comunicación es simulada (D-13).
 *
 * <p>Uso: {@code mvn -pl cliente/cliente-web -am install} y después ejecutar esta clase;
 * abrir http://localhost:8080/cu11. Médicos de ejemplo: MED-1 (pacientes PAC-1 y PAC-3)
 * y MED-2 (pacientes PAC-2 y PAC-3).
 */
public final class AplicacionClienteWeb {

    private static final int PUERTO = 8080;

    private AplicacionClienteWeb() {
    }

    public static void main(String[] args) throws IOException {
        SolicitudPruebaControlador controlador =
                new SolicitudPruebaControlador(FabricaSolicitudPruebas.crearConDatosDeEjemplo());

        HttpServer servidor = HttpServer.create(new InetSocketAddress("localhost", PUERTO), 0);
        servidor.createContext("/cu11", intercambio -> {
            if ("POST".equals(intercambio.getRequestMethod())
                    && "/cu11/solicitudes".equals(intercambio.getRequestURI().getPath())) {
                Map<String, String> campos = leerFormulario(intercambio.getRequestBody());
                RespuestaSolicitud respuesta = controlador.enviar(campos.get("idMedico"), new FormularioSolicitud(
                        campos.get("idPaciente"), campos.get("codigoTipoPrueba"),
                        campos.get("indicacionClinica"), campos.get("justificacion"), campos.get("prioridad")));
                responder(intercambio, respuesta.esCorrecta()
                        ? VistaSolicitudPruebaHtml.confirmacion(respuesta.resultado())
                        : VistaSolicitudPruebaHtml.formulario(controlador.tiposDisponibles(), respuesta));
            } else {
                responder(intercambio, VistaSolicitudPruebaHtml.formulario(controlador.tiposDisponibles(), null));
            }
        });
        servidor.start();
        System.out.println("Cliente web del CU11 en http://localhost:" + PUERTO + "/cu11");
    }

    /** Lee un cuerpo application/x-www-form-urlencoded. */
    static Map<String, String> leerFormulario(InputStream cuerpo) throws IOException {
        Map<String, String> campos = new HashMap<>();
        String texto = new String(cuerpo.readAllBytes(), StandardCharsets.UTF_8);
        for (String par : texto.split("&")) {
            if (par.isEmpty()) {
                continue;
            }
            String[] claveValor = par.split("=", 2);
            String clave = URLDecoder.decode(claveValor[0], StandardCharsets.UTF_8);
            String valor = claveValor.length > 1 ? URLDecoder.decode(claveValor[1], StandardCharsets.UTF_8) : "";
            campos.put(clave, valor);
        }
        return campos;
    }

    private static void responder(HttpExchange intercambio, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        intercambio.sendResponseHeaders(200, bytes.length);
        try (OutputStream salida = intercambio.getResponseBody()) {
            salida.write(bytes);
        }
    }
}

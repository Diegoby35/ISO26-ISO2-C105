package es.uclm.esi.iso2.cliente.web;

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

import es.uclm.esi.iso2.cliente.web.administracion.pacientes.PacientesControlador;
import es.uclm.esi.iso2.cliente.web.administracion.pacientes.PacientesHttp;
import es.uclm.esi.iso2.cliente.web.medico.agendas.AgendasControlador;
import es.uclm.esi.iso2.cliente.web.medico.agendas.AgendasHttp;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.FormularioSolicitud;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaSolicitud;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.SolicitudPruebaControlador;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.VistaSolicitudPruebaHtml;
import es.uclm.esi.iso2.servidor.FabricaAplicacion;

/**
 * Arranca el cliente web con el servidor HTTP que trae el JDK (sin dependencias).
 * El servicio se obtiene de la fábrica del servidor: la comunicación es simulada (D-13).
 *
 * <p>Uso: {@code mvn -pl cliente/cliente-web -am install} y después ejecutar esta clase
 * (opcionalmente con el puerto como primer argumento); abrir http://localhost:8080/solicitudes.
 * Médicos de ejemplo: MED-1 (pacientes PAC-1 y PAC-3) y MED-2 (pacientes PAC-2 y PAC-3).
 * La gestión de agendas (CU16) está en http://localhost:8080/agendas y los pacientes (CU23)
 * en http://localhost:8080/pacientes con el usuario administrativo ADM-1.
 */
public final class AplicacionClienteWeb {

    static final int PUERTO_POR_DEFECTO = 8080;
    static final String RUTA_SOLICITUDES = "/solicitudes";

    private static HttpServer servidorEnMarcha;

    private AplicacionClienteWeb() {
    }

    public static void main(String[] args) throws IOException {
        var servicios = FabricaAplicacion.crearConDatosDeEjemplo();
        SolicitudPruebaControlador controlador =
                new SolicitudPruebaControlador(servicios.solicitudes());
        servidorEnMarcha = iniciar(puerto(args), controlador);
        // CU16 - Gestión de agendas de realización disponibles
        AgendasControlador agendas = new AgendasControlador(servicios.agendas());
        servidorEnMarcha.createContext(AgendasHttp.RUTA_AGENDAS, intercambio -> AgendasHttp.atender(intercambio, agendas));
        PacientesControlador pacientes = new PacientesControlador(servicios.pacientes());
        servidorEnMarcha.createContext(PacientesHttp.RUTA_PACIENTES, intercambio -> PacientesHttp.atender(intercambio, pacientes));
        System.out.println("Cliente web en http://localhost:" + servidorEnMarcha.getAddress().getPort()
                + RUTA_SOLICITUDES);
    }

    /** Para el servidor arrancado por {@link #main(String[])}, si lo hay. */
    static void detener() {
        if (servidorEnMarcha != null) {
            servidorEnMarcha.stop(0);
            servidorEnMarcha = null;
        }
    }

    /** Puerto indicado en el primer argumento o, si no hay, el puerto por defecto. */
    static int puerto(String[] args) {
        return args.length > 0 ? Integer.parseInt(args[0]) : PUERTO_POR_DEFECTO;
    }

    /** Crea y arranca el servidor HTTP en localhost. Con el puerto 0 el sistema elige uno libre. */
    static HttpServer iniciar(int puerto, SolicitudPruebaControlador controlador) throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress("localhost", puerto), 0);
        servidor.createContext(RUTA_SOLICITUDES, intercambio -> atender(intercambio, controlador));
        servidor.start();
        return servidor;
    }

    /** GET muestra el formulario; POST registra la solicitud y muestra la confirmación o los errores. */
    static void atender(HttpExchange intercambio, SolicitudPruebaControlador controlador) throws IOException {
        String html;
        if ("POST".equals(intercambio.getRequestMethod())) {
            Map<String, String> campos = leerFormulario(intercambio.getRequestBody());
            RespuestaSolicitud respuesta = controlador.enviar(campos.get("idMedico"), new FormularioSolicitud(
                    campos.get("idPaciente"), campos.get("codigoTipoPrueba"),
                    campos.get("indicacionClinica"), campos.get("justificacion"), campos.get("prioridad")));
            html = respuesta.esCorrecta()
                    ? VistaSolicitudPruebaHtml.confirmacion(respuesta.resultado())
                    : VistaSolicitudPruebaHtml.formulario(controlador.tiposDisponibles(), respuesta);
        } else {
            html = VistaSolicitudPruebaHtml.formulario(controlador.tiposDisponibles(), null);
        }
        responder(intercambio, html);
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

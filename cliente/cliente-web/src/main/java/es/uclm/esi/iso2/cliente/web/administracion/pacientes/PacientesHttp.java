package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

/** Rutas HTTP del CU23. */
public final class PacientesHttp {

    public static final String RUTA_PACIENTES = "/pacientes";
    public static final String RUTA_ALTA = RUTA_PACIENTES + "/alta";
    public static final String RUTA_EDITAR = RUTA_PACIENTES + "/editar";
    public static final String RUTA_MODIFICAR = RUTA_PACIENTES + "/modificar";

    private PacientesHttp() {
    }

    public static void atender(HttpExchange intercambio, PacientesControlador controlador) throws IOException {
        String metodo = intercambio.getRequestMethod();
        String ruta = intercambio.getRequestURI().getPath();
        String html;

        if ("GET".equals(metodo) && (RUTA_PACIENTES.equals(ruta) || RUTA_EDITAR.equals(ruta))) {
            Map<String, String> campos = leerCampos(intercambio.getRequestURI().getRawQuery());
            String idUsuarioAdmin = campos.get("idUsuarioAdmin");
            if (RUTA_EDITAR.equals(ruta)) {
                RespuestaPaciente respuesta = controlador.editar(idUsuarioAdmin, campos.get("idPaciente"));
                html = respuesta.esCorrecta()
                        ? VistaPacientesHtml.formulario(idUsuarioAdmin, respuesta.paciente(), null, respuesta)
                        : VistaPacientesHtml.confirmacion(idUsuarioAdmin, respuesta);
            } else if (idUsuarioAdmin == null || idUsuarioAdmin.isBlank()) {
                html = VistaPacientesHtml.acceso();
            } else {
                html = VistaPacientesHtml.listado(idUsuarioAdmin, controlador.consultar(idUsuarioAdmin));
            }
        } else if ("POST".equals(metodo) && (RUTA_ALTA.equals(ruta) || RUTA_MODIFICAR.equals(ruta))) {
            Map<String, String> campos = leerCampos(
                    new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String idUsuarioAdmin = campos.get("idUsuarioAdmin");
            FormularioPaciente formulario = new FormularioPaciente(
                    campos.get("documentoIdentidad"),
                    campos.get("nombre"),
                    campos.get("apellidos"),
                    campos.get("fechaNacimiento"),
                    campos.get("telefono"),
                    campos.get("correo"));
            RespuestaPaciente respuesta = RUTA_ALTA.equals(ruta)
                    ? controlador.darAlta(idUsuarioAdmin, formulario)
                    : controlador.modificar(idUsuarioAdmin, campos.get("idPaciente"), formulario);
            html = VistaPacientesHtml.confirmacion(idUsuarioAdmin, respuesta);
        } else {
            intercambio.sendResponseHeaders("GET".equals(metodo) ? 404 : 405, -1);
            intercambio.close();
            return;
        }

        responder(intercambio, html);
    }

    static Map<String, String> leerCampos(String texto) {
        Map<String, String> campos = new HashMap<>();
        if (texto == null) {
            return campos;
        }
        for (String par : texto.split("&")) {
            if (par.isEmpty()) {
                continue;
            }
            String[] claveValor = par.split("=", 2);
            String clave = URLDecoder.decode(claveValor[0], StandardCharsets.UTF_8);
            String valor = claveValor.length > 1
                    ? URLDecoder.decode(claveValor[1], StandardCharsets.UTF_8) : "";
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

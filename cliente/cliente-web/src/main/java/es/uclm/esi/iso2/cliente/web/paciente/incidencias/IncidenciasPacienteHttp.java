package es.uclm.esi.iso2.cliente.web.paciente.incidencias;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU08 - Comunicar incidencias (paciente).
 *
 * <ul>
 *   <li>{@code GET /incidencias-paciente}: acceso, o, si llega el paciente, el formulario para comunicar una
 *       incidencia (con {@code idCita}, con esa cita ya elegida), sus citas y sus incidencias con su estado.</li>
 *   <li>{@code POST /incidencias-paciente/comunicar}: comunica la incidencia y redirige (303) a la página del
 *       paciente con el aviso, así que recargar no la vuelve a enviar (D-35). Si hay un error, vuelve al formulario
 *       con lo que había escrito. Un {@code GET} a esta ruta no comunica nada.</li>
 * </ul>
 */
public final class IncidenciasPacienteHttp {

    public static final String RUTA_INCIDENCIAS_PACIENTE = "/incidencias-paciente";
    public static final String RUTA_COMUNICAR = RUTA_INCIDENCIAS_PACIENTE + "/comunicar";
    static final String CAMPO_COMUNICADA = "comunicada";
    static final String AVISO_COMUNICADA = "Su incidencia se ha comunicado a Admisión. Aquí podrá ver si sigue "
            + "abierta y, cuando la cierren, su respuesta.";

    private IncidenciasPacienteHttp() {
    }

    public static void atender(HttpExchange intercambio, IncidenciasPacienteControlador controlador)
            throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idPaciente = campos.get("idPaciente");
        if (estaVacio(idPaciente)) {
            UtilidadesHttp.responder(intercambio, VistaIncidenciasPacienteHtml.acceso());
            return;
        }
        if (UtilidadesHttp.esPost(intercambio) && RUTA_COMUNICAR.equals(intercambio.getRequestURI().getPath())) {
            comunicar(intercambio, controlador, idPaciente.strip(), FormularioIncidenciaPaciente.desde(campos));
            return;
        }
        String aviso = estaVacio(campos.get(CAMPO_COMUNICADA)) ? null : AVISO_COMUNICADA;
        String idCita = campos.get("idCita");
        UtilidadesHttp.responder(intercambio, VistaIncidenciasPacienteHtml.pagina(idPaciente.strip(),
                controlador.consultar(idPaciente), FormularioIncidenciaPaciente.vacio(idCita == null ? "" : idCita.strip()),
                aviso, null));
    }

    private static void comunicar(HttpExchange intercambio, IncidenciasPacienteControlador controlador,
                                  String idPaciente, FormularioIncidenciaPaciente formulario) throws IOException {
        RespuestaIncidenciasPaciente respuesta = controlador.comunicar(idPaciente, formulario);
        if (respuesta.esCorrecta()) {
            intercambio.getResponseHeaders().set("Location", ruta(idPaciente) + "&" + CAMPO_COMUNICADA + "=si");
            intercambio.sendResponseHeaders(303, -1);
            intercambio.close();
            return;
        }
        // Se vuelve al formulario con el error y lo que había escrito; la página trae un identificador de envío nuevo
        UtilidadesHttp.responder(intercambio, VistaIncidenciasPacienteHtml.pagina(idPaciente,
                controlador.consultar(idPaciente), formulario, null, respuesta));
    }

    /** Ruta de la página del paciente para una cabecera Location (sin escapar como HTML). */
    static String ruta(String idPaciente) {
        return RUTA_INCIDENCIAS_PACIENTE + "?idPaciente=" + URLEncoder.encode(idPaciente, StandardCharsets.UTF_8);
    }
}

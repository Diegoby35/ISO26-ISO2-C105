package es.uclm.esi.iso2.cliente.web.paciente.cancelaciones;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU04 - Solicitud de cancelación de citas programadas.
 *
 * <ul>
 *   <li>{@code GET /cancelar-citas}: acceso, o agenda del paciente si llega el paciente.</li>
 *   <li>{@code POST /cancelar-citas/solicitar}: solicita la cancelación y vuelve a mostrar la agenda. Un
 *       {@code GET} a esta ruta solo muestra la agenda, no cancela.</li>
 * </ul>
 */
public final class CancelacionesPacienteHttp {

    public static final String RUTA_CANCELAR_CITAS = "/cancelar-citas";
    public static final String RUTA_SOLICITAR = RUTA_CANCELAR_CITAS + "/solicitar";

    private CancelacionesPacienteHttp() {
    }

    public static void atender(HttpExchange intercambio, CancelacionesPacienteControlador controlador)
            throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idPaciente = campos.get("idPaciente");
        String html;
        if (estaVacio(idPaciente)) {
            html = VistaCancelacionesPacienteHtml.acceso(idPaciente);
        } else if (RUTA_SOLICITAR.equals(ruta) && UtilidadesHttp.esPost(intercambio)) {
            html = solicitar(controlador, idPaciente, campos.get("idCita"), campos.get("motivo"));
        } else {
            html = VistaCancelacionesPacienteHtml.agenda(idPaciente, controlador.consultarAgenda(idPaciente),
                    null, null, null, null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    private static String solicitar(CancelacionesPacienteControlador controlador, String idPaciente, String idCita,
                                    String motivo) {
        RespuestaCancelacionesPaciente respuesta = controlador.solicitarCancelacion(idPaciente, idCita, motivo);
        RespuestaCancelacionesPaciente agenda = controlador.consultarAgenda(idPaciente);
        if (respuesta.esCorrecta()) {
            return VistaCancelacionesPacienteHtml.agenda(idPaciente, agenda, respuesta.solicitud().aviso(), null,
                    null, null);
        }
        // Se vuelve a la agenda con el error y con el motivo que había escrito el paciente en esa cita
        return VistaCancelacionesPacienteHtml.agenda(idPaciente, agenda, null, respuesta, idCita, motivo);
    }
}

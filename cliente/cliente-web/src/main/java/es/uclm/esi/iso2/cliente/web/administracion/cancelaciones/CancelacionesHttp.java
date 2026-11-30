package es.uclm.esi.iso2.cliente.web.administracion.cancelaciones;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU26 - Cancelación de una cita.
 *
 * <ul>
 *   <li>{@code GET /cancelaciones}: acceso, o citas del paciente si llegan administrativo y paciente.</li>
 *   <li>{@code POST /cancelaciones/cancelar}: cancela una cita y vuelve a mostrar las citas del paciente.</li>
 * </ul>
 */
public final class CancelacionesHttp {

    public static final String RUTA_CANCELACIONES = "/cancelaciones";
    public static final String RUTA_CANCELAR = RUTA_CANCELACIONES + "/cancelar";

    private CancelacionesHttp() {
    }

    public static void atender(HttpExchange intercambio, CancelacionesControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdmin = campos.get("idAdministrativo");
        String idPaciente = campos.get("idPaciente");
        String html;
        if (RUTA_CANCELAR.equals(ruta) && UtilidadesHttp.esPost(intercambio)) {
            html = cancelar(controlador, idAdmin, idPaciente, campos.get("idCita"), campos.get("motivo"));
        } else if (estaVacio(idAdmin) || estaVacio(idPaciente)) {
            html = VistaCancelacionesHtml.acceso(idAdmin, idPaciente);
        } else {
            html = VistaCancelacionesHtml.citas(idAdmin, controlador.consultar(idAdmin, idPaciente), null, null, null, null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    private static String cancelar(CancelacionesControlador controlador, String idAdmin, String idPaciente,
                                   String idCita, String motivo) {
        RespuestaCancelaciones respuesta = controlador.cancelar(idAdmin, idCita, motivo);
        String paciente = !estaVacio(idPaciente) ? idPaciente
                : respuesta.esCorrecta() ? respuesta.cancelacion().idPaciente() : null;
        if (estaVacio(paciente)) {
            return VistaCancelacionesHtml.acceso(idAdmin, null);
        }
        RespuestaCancelaciones citas = controlador.consultar(idAdmin, paciente);
        if (respuesta.esCorrecta()) {
            return VistaCancelacionesHtml.citas(idAdmin, citas, respuesta.cancelacion().aviso(), null, null, null);
        }
        // Se vuelve a la lista con el error y con el motivo que había escrito el usuario en esa cita
        return VistaCancelacionesHtml.citas(idAdmin, citas, null, respuesta, idCita, motivo);
    }
}

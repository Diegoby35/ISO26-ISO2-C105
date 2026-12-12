package es.uclm.esi.iso2.cliente.web.paciente.cambios;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU03 - Solicitud de cambio de citas programadas.
 *
 * <ul>
 *   <li>{@code GET /cambiar-citas}: acceso, o agenda del paciente si llega el paciente; con {@code idCita}, además,
 *       el formulario para pedir el cambio de esa cita.</li>
 *   <li>{@code POST /cambiar-citas/solicitar}: registra la solicitud y vuelve a mostrar la agenda. Si hay un error,
 *       vuelve al formulario con lo que había escrito el paciente. Un {@code GET} a esta ruta no registra nada.</li>
 * </ul>
 */
public final class CambiosCitasHttp {

    public static final String RUTA_CAMBIAR_CITAS = "/cambiar-citas";
    public static final String RUTA_SOLICITAR = RUTA_CAMBIAR_CITAS + "/solicitar";

    private CambiosCitasHttp() {
    }

    public static void atender(HttpExchange intercambio, CambiosCitasControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idPaciente = campos.get("idPaciente");
        String html;
        if (estaVacio(idPaciente)) {
            html = VistaCambiosCitasHtml.acceso();
        } else if (RUTA_SOLICITAR.equals(ruta) && UtilidadesHttp.esPost(intercambio)) {
            html = solicitar(controlador, idPaciente, FormularioCambio.desde(campos));
        } else {
            String idCita = campos.get("idCita");
            FormularioCambio formulario = estaVacio(idCita) ? null : FormularioCambio.vacio(idCita.strip());
            html = VistaCambiosCitasHtml.agenda(idPaciente, controlador.consultarAgenda(idPaciente), formulario, null,
                    null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    private static String solicitar(CambiosCitasControlador controlador, String idPaciente, FormularioCambio formulario) {
        RespuestaCambiosCitas respuesta = controlador.solicitarCambio(idPaciente, formulario);
        RespuestaCambiosCitas agenda = controlador.consultarAgenda(idPaciente);
        if (respuesta.esCorrecta()) {
            return VistaCambiosCitasHtml.agenda(idPaciente, agenda, null, respuesta.solicitud().aviso(), null);
        }
        // Se vuelve al formulario con el error y lo que había escrito el paciente
        return VistaCambiosCitasHtml.agenda(idPaciente, agenda, formulario, null, respuesta);
    }
}

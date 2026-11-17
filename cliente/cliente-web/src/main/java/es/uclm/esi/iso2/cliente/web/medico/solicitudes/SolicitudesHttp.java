package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU11. {@code AplicacionClienteWeb} registra esta ruta junto a las de
 * los demás casos de uso, igual que el CU16 (D-17).
 */
public final class SolicitudesHttp {

    public static final String RUTA_SOLICITUDES = "/solicitudes";

    private SolicitudesHttp() {
    }

    /** GET muestra el formulario; POST registra la solicitud y muestra la confirmación o los errores. */
    public static void atender(HttpExchange intercambio, SolicitudPruebaControlador controlador) throws IOException {
        String html;
        if (UtilidadesHttp.esPost(intercambio)) {
            Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
            FormularioSolicitud formulario = new FormularioSolicitud(campos.get("idPaciente"),
                    campos.get("codigoTipoPrueba"), campos.get("indicacionClinica"), campos.get("justificacion"),
                    campos.get("prioridad"));
            RespuestaSolicitud respuesta = controlador.enviar(campos.get("idMedico"), formulario);
            html = respuesta.esCorrecta()
                    ? VistaSolicitudPruebaHtml.confirmacion(respuesta.resultado())
                    : VistaSolicitudPruebaHtml.formulario(controlador.tiposDisponibles(), respuesta,
                            campos.get("idMedico"), formulario);
        } else {
            html = VistaSolicitudPruebaHtml.formulario(controlador.tiposDisponibles(), null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

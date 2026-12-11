package es.uclm.esi.iso2.cliente.web.paciente.informes;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU06 - Notificación de disponibilidad de informes (D-49).
 *
 * <ul>
 *   <li>{@code GET /avisos-informes}: acceso, o los avisos del paciente si llega el paciente. No cambia datos.</li>
 *   <li>{@code POST /avisos-informes/leido}: marca un aviso como leído y vuelve a mostrar los avisos.</li>
 * </ul>
 * <p>Avisar de los informes lo hace el temporizador del sistema, así que no hay ninguna ruta para eso.</p>
 */
public final class AvisosInformesHttp {

    public static final String RUTA_AVISOS_INFORMES = "/avisos-informes";
    public static final String RUTA_MARCAR_LEIDO = RUTA_AVISOS_INFORMES + "/leido";

    private AvisosInformesHttp() {
    }

    public static void atender(HttpExchange intercambio, AvisosInformesControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idPaciente = campos.get("idPaciente");
        String html;
        if (estaVacio(idPaciente)) {
            html = VistaAvisosInformesHtml.acceso(idPaciente);
        } else if (RUTA_MARCAR_LEIDO.equals(ruta) && UtilidadesHttp.esPost(intercambio)) {
            html = VistaAvisosInformesHtml.avisos(idPaciente,
                    controlador.marcarComoLeido(idPaciente, campos.get("idAviso")));
        } else {
            html = VistaAvisosInformesHtml.avisos(idPaciente, controlador.consultarAvisos(idPaciente));
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

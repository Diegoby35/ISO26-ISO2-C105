package es.uclm.esi.iso2.cliente.web.medico.agendas;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU16. {@code AplicacionClienteWeb} registra esta ruta junto a las de
 * los demás casos de uso; así el CU16 no toca el código de arranque más que para registrarse.
 */
public final class AgendasHttp {

    public static final String RUTA_AGENDAS = "/agendas";
    public static final String RUTA_BLOQUEAR = RUTA_AGENDAS + "/bloquear";
    public static final String RUTA_DESBLOQUEAR = RUTA_AGENDAS + "/desbloquear";

    private AgendasHttp() {
    }

    /**
     * GET sin agenda muestra el formulario para abrirla; GET con médico y agenda muestra el detalle;
     * POST a /bloquear o /desbloquear cambia el hueco y vuelve a mostrar la agenda.
     */
    public static void atender(HttpExchange intercambio, AgendasControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idMedico = campos.get("idMedico");
        String idAgenda = campos.get("idAgenda");
        String html;
        if (post && RUTA_BLOQUEAR.equals(ruta)) {
            html = VistaAgendasHtml.detalle(idMedico,
                    controlador.bloquear(idMedico, idAgenda, campos.get("hora"), campos.get("motivo")), idAgenda);
        } else if (post && RUTA_DESBLOQUEAR.equals(ruta)) {
            html = VistaAgendasHtml.detalle(idMedico,
                    controlador.desbloquear(idMedico, idAgenda, campos.get("hora")), idAgenda);
        } else if (estaVacio(idMedico) || estaVacio(idAgenda)) {
            html = VistaAgendasHtml.abrirAgenda(idMedico, idAgenda);
        } else {
            html = VistaAgendasHtml.detalle(idMedico, controlador.verAgenda(idMedico, idAgenda), idAgenda);
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

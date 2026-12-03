package es.uclm.esi.iso2.cliente.web.administracion.seguimiento;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU13 - Generación automática de citas de seguimiento. {@code GET} muestra las
 * necesidades pendientes; {@code POST /citas-seguimiento/generar} lanza la generación a mano (el servidor la
 * lanza solo con su temporizador).
 */
public final class SeguimientoCitasHttp {

    public static final String RUTA_SEGUIMIENTO_CITAS = "/citas-seguimiento";
    public static final String RUTA_GENERAR = RUTA_SEGUIMIENTO_CITAS + "/generar";

    private SeguimientoCitasHttp() {
    }

    public static void atender(HttpExchange intercambio, SeguimientoCitasControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdmin = campos.get("idAdministrativo");
        String html;

        if (estaVacio(idAdmin)) {
            html = VistaSeguimientoCitasHtml.acceso();
        } else if (RUTA_GENERAR.equals(ruta) && post) {
            RespuestaSeguimientoCitas generacion = controlador.generarAhora(idAdmin);
            html = VistaSeguimientoCitasHtml.listado(idAdmin, controlador.consultarPendientes(idAdmin), generacion);
        } else {
            html = VistaSeguimientoCitasHtml.listado(idAdmin, controlador.consultarPendientes(idAdmin), null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

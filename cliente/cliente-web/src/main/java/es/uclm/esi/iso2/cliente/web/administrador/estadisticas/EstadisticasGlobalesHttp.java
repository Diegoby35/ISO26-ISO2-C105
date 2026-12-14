package es.uclm.esi.iso2.cliente.web.administrador.estadisticas;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/** Atiende la pantalla de estadísticas globales, que solo realiza consultas GET (CU37). */
public final class EstadisticasGlobalesHttp {

    public static final String RUTA_ESTADISTICAS = "/estadisticas-globales";

    private EstadisticasGlobalesHttp() {
    }

    public static void atender(HttpExchange intercambio, EstadisticasGlobalesControlador controlador)
            throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdministrador = campos.get("idAdministrador");
        RespuestaEstadisticasGlobales respuesta = estaVacio(idAdministrador)
                ? null : controlador.consultar(idAdministrador);
        UtilidadesHttp.responder(intercambio, VistaEstadisticasGlobalesHtml.pagina(idAdministrador, respuesta));
    }
}

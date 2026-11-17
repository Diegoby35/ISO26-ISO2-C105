package es.uclm.esi.iso2.cliente.web.inicio;

import java.io.IOException;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende la raíz del cliente web. El servidor del JDK envía aquí toda ruta que ningún caso de uso ha
 * registrado, así que solo la raíz muestra el menú y el resto responde 404.
 */
public final class InicioHttp {

    private InicioHttp() {
    }

    public static void atender(HttpExchange intercambio) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        if (PaginaHtml.RUTA_INICIO.equals(ruta)) {
            UtilidadesHttp.responder(intercambio, VistaInicioHtml.inicio());
        } else {
            UtilidadesHttp.responder(intercambio, 404, VistaInicioHtml.noEncontrada(ruta));
        }
    }
}

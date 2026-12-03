package es.uclm.esi.iso2.cliente.web.administrador.actividad;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU34. {@code AplicacionClienteWeb} registra esta ruta junto a las de
 * los demás casos de uso (D-17). La auditoría es solo de lectura, así que solo hay GET.
 */
public final class ActividadHttp {

    public static final String RUTA_ACTIVIDAD = "/actividad";

    private ActividadHttp() {
    }

    /**
     * Sin administrador muestra solo el formulario de filtros; con él muestra los eventos que cumplen los
     * filtros (o el error del servidor) debajo del formulario relleno. Los filtros son opcionales.
     */
    public static void atender(HttpExchange intercambio, ActividadControlador controlador) throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdministrador = campos.get("idAdministrador");
        String idUsuario = campos.get("idUsuario");
        String desde = campos.get("desde");
        String hasta = campos.get("hasta");
        String tipo = campos.get("tipo");
        RespuestaActividad respuesta = estaVacio(idAdministrador)
                ? null : controlador.consultar(idAdministrador, idUsuario, desde, hasta, tipo);
        UtilidadesHttp.responder(intercambio,
                VistaActividadHtml.busqueda(idAdministrador, idUsuario, desde, hasta, tipo, respuesta));
    }
}

package es.uclm.esi.iso2.cliente.web.administrador.auditoria;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU35. {@code AplicacionClienteWeb} registra esta ruta junto a las de
 * los demás casos de uso (D-17). La auditoría es solo de lectura, así que solo hay GET.
 */
public final class AuditoriaHttp {

    public static final String RUTA_AUDITORIA = "/auditoria";

    private AuditoriaHttp() {
    }

    /**
     * Sin administrador o sin paciente muestra el formulario de búsqueda; con los dos muestra los accesos
     * del paciente (o el error del servidor) debajo del formulario relleno.
     */
    public static void atender(HttpExchange intercambio, AuditoriaControlador controlador) throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdministrador = campos.get("idAdministrador");
        String idPaciente = campos.get("idPaciente");
        String desde = campos.get("desde");
        String hasta = campos.get("hasta");
        String html = estaVacio(idAdministrador) || estaVacio(idPaciente)
                ? VistaAuditoriaHtml.busqueda(idAdministrador, idPaciente, desde, hasta, null)
                : VistaAuditoriaHtml.busqueda(idAdministrador, idPaciente, desde, hasta,
                        controlador.consultar(idAdministrador, idPaciente, desde, hasta));
        UtilidadesHttp.responder(intercambio, html);
    }
}

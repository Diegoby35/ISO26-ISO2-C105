package es.uclm.esi.iso2.cliente.web.administracion.bajas;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoBajaPaciente;

/**
 * Atiende las peticiones HTTP del CU24. {@code AplicacionClienteWeb} registra esta ruta junto a las de los
 * demás casos de uso (D-17). La baja solo se hace por POST: un GET a la confirmación nunca da de baja.
 */
public final class BajasHttp {

    public static final String RUTA_BAJAS = "/bajas";
    public static final String RUTA_CONFIRMAR = RUTA_BAJAS + "/confirmar";

    private BajasHttp() {
    }

    /**
     * GET sin administrativo muestra el acceso; con él, el buscador de pacientes activos. GET a /confirmar
     * muestra al paciente y pide el motivo; POST a /confirmar da de baja y muestra el resultado. Si el servidor
     * rechaza la baja, se vuelve a la confirmación con el error y con el motivo que había escrito.
     */
    public static void atender(HttpExchange intercambio, BajasControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdministrativo = campos.get("idAdministrativo");
        String html;
        if (RUTA_CONFIRMAR.equals(ruta)) {
            String idPaciente = campos.get("idPaciente");
            html = post
                    ? baja(controlador, idAdministrativo, idPaciente, campos.get("motivo"))
                    : VistaBajasHtml.confirmacion(idAdministrativo, controlador.consultar(idAdministrativo, idPaciente),
                            null, null);
        } else if (estaVacio(idAdministrativo)) {
            html = VistaBajasHtml.acceso();
        } else {
            String filtro = campos.get("filtro");
            html = VistaBajasHtml.listado(idAdministrativo, filtro, controlador.listar(idAdministrativo, filtro));
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    private static String baja(BajasControlador controlador, String idAdministrativo, String idPaciente, String motivo) {
        RespuestaBajas<ResultadoBajaPaciente> respuesta = controlador.darDeBaja(idAdministrativo, idPaciente, motivo);
        if (respuesta.esCorrecta()) {
            return VistaBajasHtml.bajaHecha(idAdministrativo, respuesta.resultado());
        }
        // Sin permisos no se vuelve a consultar al paciente: se muestra solo el error de la baja
        RespuestaBajas<ResultadoBajaPaciente> paciente = respuesta.tipoError() == RespuestaBajas.TipoError.PERMISOS
                ? respuesta : controlador.consultar(idAdministrativo, idPaciente);
        return VistaBajasHtml.confirmacion(idAdministrativo, paciente, motivo, respuesta);
    }
}

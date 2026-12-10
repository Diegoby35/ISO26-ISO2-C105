package es.uclm.esi.iso2.cliente.web.administracion.huecos;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU30 - Gestión de huecos en la agenda.
 */
public final class HuecosAgendaHttp {

    public static final String RUTA_HUECOS = "/huecos";
    public static final String RUTA_ASIGNAR = RUTA_HUECOS + "/asignar";

    private HuecosAgendaHttp() {
    }

    public static void atender(HttpExchange intercambio, HuecosAgendaControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdmin = campos.get("idAdministrativo");
        String modalidad = campos.get("modalidad");
        String html;

        if (RUTA_ASIGNAR.equals(ruta) && post) {
            html = asignar(controlador, idAdmin, modalidad,
                    campos.get("idAgenda"), campos.get("hora"), campos.get("idEntrada"));
        } else if (estaVacio(idAdmin)) {
            html = VistaHuecosAgendaHtml.acceso();
        } else {
            RespuestaHuecosAgenda consulta = controlador.consultar(idAdmin, modalidad);
            html = VistaHuecosAgendaHtml.listado(idAdmin, modalidad, consulta, null, null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    private static String asignar(HuecosAgendaControlador controlador, String idAdmin, String modalidad,
                                  String idAgenda, String hora, String idEntrada) {
        RespuestaHuecosAgenda asignacion = controlador.asignar(idAdmin, idAgenda, hora, idEntrada);
        RespuestaHuecosAgenda consulta = controlador.consultar(idAdmin, modalidad);
        if (asignacion.esCorrecta()) {
            return VistaHuecosAgendaHtml.listado(idAdmin, modalidad, consulta, asignacion.asignacion().aviso(), null);
        }
        return VistaHuecosAgendaHtml.listado(idAdmin, modalidad, consulta, null, asignacion);
    }
}

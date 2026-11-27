package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/** Atiende la consulta de solo lectura del CU15 en la ruta independiente /consulta-solicitudes. */
public final class ConsultaSolicitudesHttp {

    public static final String RUTA_CONSULTA_SOLICITUDES = "/consulta-solicitudes";

    private ConsultaSolicitudesHttp() {
    }

    public static void atender(HttpExchange intercambio, ConsultaSolicitudesControlador controlador)
            throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        FormularioConsultaSolicitudes formulario = FormularioConsultaSolicitudes.desdeCampos(campos);
        RespuestaConsultaSolicitudes respuesta = estaVacio(formulario.idMedico())
                ? null : controlador.consultar(formulario);
        UtilidadesHttp.responder(intercambio, VistaConsultaSolicitudesHtml.consulta(formulario, respuesta));
    }
}

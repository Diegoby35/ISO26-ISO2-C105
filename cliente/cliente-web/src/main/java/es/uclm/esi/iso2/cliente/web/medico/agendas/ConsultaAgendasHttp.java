package es.uclm.esi.iso2.cliente.web.medico.agendas;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU17. Es una consulta de solo lectura (D-18), así que solo hay GET:
 * sin médico se muestra el formulario de filtros vacío; con médico, el formulario y las agendas.
 */
public final class ConsultaAgendasHttp {

    public static final String RUTA_CONSULTA_AGENDAS = "/consulta-agendas";

    private ConsultaAgendasHttp() {
    }

    public static void atender(HttpExchange intercambio, ConsultaAgendasControlador controlador) throws IOException {
        FormularioConsultaAgendas formulario =
                FormularioConsultaAgendas.desdeCampos(UtilidadesHttp.leerCampos(intercambio));
        RespuestaConsultaAgendas respuesta = estaVacio(formulario.idMedico()) ? null : controlador.consultar(formulario);
        UtilidadesHttp.responder(intercambio, VistaConsultaAgendasHtml.consulta(formulario, respuesta));
    }
}

package es.uclm.esi.iso2.cliente.web.paciente.citas;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU01 - Consulta de citas programadas. Solo hay una consulta, así que la ruta
 * es {@code GET} y no cambia datos: sin paciente muestra el acceso; con él, sus citas con los filtros de fecha,
 * tipo y estado.
 */
public final class CitasPacienteHttp {

    public static final String RUTA_MIS_CITAS = "/mis-citas";

    private CitasPacienteHttp() {
    }

    public static void atender(HttpExchange intercambio, CitasPacienteControlador controlador) throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idPaciente = campos.get("idPaciente");
        String html;
        if (estaVacio(idPaciente)) {
            html = VistaCitasPacienteHtml.acceso();
        } else {
            FiltrosCitas filtros = new FiltrosCitas(campos.get("desde"), campos.get("hasta"), campos.get("tipo"),
                    campos.get("estado"));
            html = VistaCitasPacienteHtml.citas(idPaciente, filtros, controlador.consultar(idPaciente, filtros.desde(),
                    filtros.hasta(), filtros.tipo(), filtros.estado()));
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

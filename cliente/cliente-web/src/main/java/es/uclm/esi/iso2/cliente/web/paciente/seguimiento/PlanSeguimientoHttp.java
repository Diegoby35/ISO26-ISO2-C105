package es.uclm.esi.iso2.cliente.web.paciente.seguimiento;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU10 - Acceso a información sobre pruebas de seguimiento y revisiones periódicas.
 * Es una consulta, así que solo hay {@code GET} y no cambia datos (la prescripción no se toca, D-44).
 *
 * <ul>
 *   <li>{@code GET /plan-seguimiento}: acceso, o plan de seguimiento si llega el paciente.</li>
 * </ul>
 */
public final class PlanSeguimientoHttp {

    public static final String RUTA_PLAN_SEGUIMIENTO = "/plan-seguimiento";

    private PlanSeguimientoHttp() {
    }

    public static void atender(HttpExchange intercambio, PlanSeguimientoControlador controlador) throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idPaciente = campos.get("idPaciente");
        String html = estaVacio(idPaciente)
                ? VistaPlanSeguimientoHtml.acceso(idPaciente)
                : VistaPlanSeguimientoHtml.plan(idPaciente, controlador.consultarPlan(idPaciente));
        UtilidadesHttp.responder(intercambio, html);
    }
}

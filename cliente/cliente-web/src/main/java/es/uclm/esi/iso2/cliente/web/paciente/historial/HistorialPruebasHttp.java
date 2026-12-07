package es.uclm.esi.iso2.cliente.web.paciente.historial;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU07 - Consulta del historial de pruebas realizadas. Solo hay consultas, así
 * que todas las rutas son {@code GET} y ninguna cambia datos.
 *
 * <ul>
 *   <li>{@code GET /historial-pruebas}: acceso, o historial si llega el paciente.</li>
 *   <li>{@code GET /historial-pruebas/prueba}: detalle y resultado de una prueba del paciente.</li>
 * </ul>
 */
public final class HistorialPruebasHttp {

    public static final String RUTA_HISTORIAL_PRUEBAS = "/historial-pruebas";
    public static final String RUTA_PRUEBA = RUTA_HISTORIAL_PRUEBAS + "/prueba";

    private HistorialPruebasHttp() {
    }

    public static void atender(HttpExchange intercambio, HistorialPruebasControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idPaciente = campos.get("idPaciente");
        String idCita = campos.get("idCita");
        String html;
        if (estaVacio(idPaciente)) {
            html = VistaHistorialPruebasHtml.acceso(idPaciente);
        } else if (RUTA_PRUEBA.equals(ruta) && !estaVacio(idCita)) {
            html = VistaHistorialPruebasHtml.detalle(idPaciente, controlador.consultarPrueba(idPaciente, idCita));
        } else {
            html = VistaHistorialPruebasHtml.historial(idPaciente, controlador.consultarHistorial(idPaciente));
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

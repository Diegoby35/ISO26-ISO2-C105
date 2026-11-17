package es.uclm.esi.iso2.cliente.web.administracion.citas;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU25. {@code AplicacionClienteWeb} registra esta ruta junto a las de
 * los demás casos de uso (D-17).
 */
public final class CitasHttp {

    public static final String RUTA_CITAS = "/citas";
    public static final String RUTA_PROGRAMAR = RUTA_CITAS + "/programar";
    public static final String RUTA_REPROGRAMAR = RUTA_CITAS + "/reprogramar";
    public static final String RUTA_REALIZADA = RUTA_CITAS + "/realizada";
    public static final String RUTA_CANCELAR = RUTA_CITAS + "/cancelar";
    public static final String RUTA_HISTORIAL = RUTA_CITAS + "/historial";
    public static final String RUTA_DETALLE = RUTA_CITAS + "/detalle";

    private CitasHttp() {
    }

    /**
     * POST a /programar, /reprogramar, /realizada o /cancelar ejecuta la operación y muestra la cita;
     * GET a /historial o /detalle consulta las citas; cualquier otra petición muestra el panel.
     */
    public static void atender(HttpExchange intercambio, CitasControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdministrativo = campos.get("idAdministrativo");
        String idCita = campos.get("idCita");
        String html;
        if (post && RUTA_PROGRAMAR.equals(ruta)) {
            FormularioCita formulario = new FormularioCita(campos.get("idPaciente"), campos.get("tipoCita"),
                    campos.get("idDoctor"), campos.get("idSalaOEquipo"), campos.get("fechaHora"));
            RespuestaCitas respuesta = controlador.programar(idAdministrativo, formulario);
            html = respuesta.esCorrecta()
                    ? VistaCitasHtml.citas(idAdministrativo, "Cita programada", respuesta)
                    : VistaCitasHtml.panel(idAdministrativo, formulario, respuesta);
        } else if (post && RUTA_REPROGRAMAR.equals(ruta)) {
            html = VistaCitasHtml.citas(idAdministrativo, "Cita reprogramada",
                    controlador.reprogramar(idAdministrativo, idCita, campos.get("fechaHora")));
        } else if (post && RUTA_REALIZADA.equals(ruta)) {
            html = VistaCitasHtml.citas(idAdministrativo, "Cita realizada",
                    controlador.marcarRealizada(idAdministrativo, idCita));
        } else if (post && RUTA_CANCELAR.equals(ruta)) {
            html = VistaCitasHtml.citas(idAdministrativo, "Cita cancelada",
                    controlador.cancelar(idAdministrativo, idCita));
        } else if (RUTA_HISTORIAL.equals(ruta) && !estaVacio(idAdministrativo)) {
            html = VistaCitasHtml.citas(idAdministrativo, "Historial de citas del paciente",
                    controlador.historial(idAdministrativo, campos.get("idPaciente")));
        } else if (RUTA_DETALLE.equals(ruta) && !estaVacio(idAdministrativo)) {
            html = VistaCitasHtml.citas(idAdministrativo, "Detalle de la cita",
                    controlador.consultar(idAdministrativo, idCita));
        } else {
            html = VistaCitasHtml.panel(idAdministrativo, null, null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

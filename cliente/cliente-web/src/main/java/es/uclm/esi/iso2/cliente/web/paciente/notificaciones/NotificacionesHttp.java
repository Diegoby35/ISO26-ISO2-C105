package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU05 - Recepción de notificaciones y recordatorios de citas (D-43).
 * {@code GET /notificaciones-citas} muestra el buzón del paciente (y las instrucciones de una cita si se indica)
 * y no cambia datos; {@code POST /notificaciones-citas/leida} marca un recordatorio como leído. Programar y
 * remitir los recordatorios lo hace el temporizador del sistema, así que no hay ninguna ruta para eso.
 */
public final class NotificacionesHttp {

    /** Buzón de recordatorios e instrucciones del paciente. */
    public static final String RUTA_NOTIFICACIONES = "/notificaciones-citas";
    /** Marca un recordatorio como leído (solo POST). */
    public static final String RUTA_MARCAR_LEIDA = RUTA_NOTIFICACIONES + "/leida";

    private NotificacionesHttp() {
    }

    public static void atender(HttpExchange intercambio, NotificacionesControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String paciente = campos.get("paciente");
        String html;
        if (UtilidadesHttp.estaVacio(paciente)) {
            html = VistaNotificacionesHtml.acceso();
        } else if (RUTA_MARCAR_LEIDA.equals(ruta) && UtilidadesHttp.esPost(intercambio)) {
            html = VistaNotificacionesHtml.renderizar(controlador.marcarComoLeida(paciente, campos.get("notificacion")));
        } else {
            html = VistaNotificacionesHtml.renderizar(controlador.consultarBuzonPaciente(paciente, campos.get("cita")));
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

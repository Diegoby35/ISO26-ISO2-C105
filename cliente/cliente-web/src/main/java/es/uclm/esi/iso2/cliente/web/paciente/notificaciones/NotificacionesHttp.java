package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;

/**
 * Atiende las peticiones HTTP del CU05 - Recepción de notificaciones y recordatorios de citas (D-39).
 * {@code GET /notificaciones-citas} muestra el buzón del paciente (y las instrucciones de una cita si se indica);
 * {@code POST /notificaciones-citas/procesar} programa y remite a mano los recordatorios pendientes (el servidor
 * lo hace solo con su temporizador).
 */
public final class NotificacionesHttp {

    /** Buzón de recordatorios e instrucciones del paciente. */
    public static final String RUTA_NOTIFICACIONES = "/notificaciones-citas";
    /** Procesa a mano los recordatorios pendientes (lo mismo que hace el temporizador). */
    public static final String RUTA_PROCESAR = RUTA_NOTIFICACIONES + "/procesar";

    static final String PACIENTE_POR_DEFECTO = "PAC-1";
    static final int ANTELACION_POR_DEFECTO = 24;

    private NotificacionesHttp() {
    }

    public static void atender(HttpExchange intercambio, NotificacionesControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String paciente = UtilidadesHttp.estaVacio(campos.get("paciente"))
                ? PACIENTE_POR_DEFECTO : campos.get("paciente").trim();
        RespuestaNotificaciones respuesta;
        if (RUTA_PROCESAR.equals(ruta) && UtilidadesHttp.esPost(intercambio)) {
            respuesta = controlador.ejecutarRecordatoriosPendientes(paciente,
                    antelacion(campos.get("antelacion")), canal(campos.get("canal")));
        } else {
            respuesta = controlador.consultarBuzonPaciente(paciente, campos.get("cita"));
        }
        UtilidadesHttp.responder(intercambio, VistaNotificacionesHtml.renderizar(respuesta));
    }

    /** Antelación en horas del formulario; si falta o no es un número positivo, la de por defecto. */
    static int antelacion(String valor) {
        try {
            int horas = Integer.parseInt(valor == null ? "" : valor.trim());
            return horas > 0 ? horas : ANTELACION_POR_DEFECTO;
        } catch (NumberFormatException e) {
            return ANTELACION_POR_DEFECTO;
        }
    }

    /** Canal del formulario; si falta o no existe, la app móvil. */
    static CanalNotificacion canal(String valor) {
        try {
            return CanalNotificacion.valueOf(valor == null ? "" : valor.trim());
        } catch (IllegalArgumentException e) {
            return CanalNotificacion.APP_MOVIL;
        }
    }
}

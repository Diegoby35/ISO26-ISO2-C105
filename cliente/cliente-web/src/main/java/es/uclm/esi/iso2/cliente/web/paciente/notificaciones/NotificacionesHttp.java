package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.uclm.esi.iso2.cliente.web.comun.AtencionHttp;
import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;

/** Rutas HTTP para el módulo paciente de notificaciones y recordatorios (CU05). */
public class NotificacionesHttp {

    private final NotificacionesControlador controlador;

    public NotificacionesHttp(NotificacionesControlador controlador) {
        this.controlador = Objects.requireNonNull(controlador);
    }

    public void registrar(HttpServer servidor) {
        servidor.createContext("/notificaciones-citas", this::atenderConsulta);
        servidor.createContext("/notificaciones-citas/procesar", this::atenderProcesamiento);
    }

    private void atenderConsulta(HttpExchange intercambio) throws IOException {
        AtencionHttp.ejecutar(intercambio, () -> {
            Map<String, String> params = UtilidadesHttp.parametrosConsulta(intercambio);
            String paciente = params.getOrDefault("paciente", "PAC-1");
            String cita = params.get("cita");
            RespuestaNotificaciones resp = controlador.consultarBuzonPaciente(paciente, cita);
            UtilidadesHttp.responderHtml(intercambio, 200, VistaNotificacionesHtml.renderizar(resp));
        });
    }

    private void atenderProcesamiento(HttpExchange intercambio) throws IOException {
        AtencionHttp.ejecutar(intercambio, () -> {
            Map<String, String> form = UtilidadesHttp.parametrosFormulario(intercambio);
            String paciente = form.getOrDefault("paciente", "PAC-1");
            int antelacion = Integer.parseInt(form.getOrDefault("antelacion", "24"));
            CanalNotificacion canal = CanalNotificacion.valueOf(form.getOrDefault("canal", "APP_MOVIL"));
            RespuestaNotificaciones resp = controlador.ejecutarRecordatoriosPendientes(paciente, antelacion, canal);
            UtilidadesHttp.responderHtml(intercambio, 200, VistaNotificacionesHtml.renderizar(resp));
        });
    }
}
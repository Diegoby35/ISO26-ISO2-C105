package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.INotificacionRecordatoriosService;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoInstruccionesPreparacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoNotificacionCita;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoProgramacionRecordatorios;

import java.util.List;
import java.util.Objects;

/** Controlador de aplicación web para el CU05 (cliente paciente y disparador de recordatorios). */
public class NotificacionesControlador {

    private final INotificacionRecordatoriosService servicio;

    public NotificacionesControlador(INotificacionRecordatoriosService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaNotificaciones consultarBuzonPaciente(String idPaciente, String idCitaDetalle) {
        String paciente = idPaciente == null || idPaciente.isBlank() ? "PAC-1" : idPaciente.trim();
        try {
            List<ResultadoNotificacionCita> lista = servicio.recibirRecordatorios(paciente, paciente);
            ResultadoInstruccionesPreparacion instrucciones = null;
            if (idCitaDetalle != null && !idCitaDetalle.isBlank()) {
                instrucciones = servicio.consultarInstruccionesPreparacion(paciente, paciente, idCitaDetalle.trim());
            }
            return new RespuestaNotificaciones(paciente, idCitaDetalle, lista, instrucciones, null, null);
        } catch (RuntimeException ex) {
            return new RespuestaNotificaciones(paciente, idCitaDetalle, List.of(), null, null, ex.getMessage());
        }
    }

    public RespuestaNotificaciones ejecutarRecordatoriosPendientes(String idPaciente, int antelacionHoras, CanalNotificacion canal) {
        String paciente = idPaciente == null || idPaciente.isBlank() ? "PAC-1" : idPaciente.trim();
        try {
            ResultadoProgramacionRecordatorios res = servicio.procesarRecordatoriosPendientes(antelacionHoras, canal);
            List<ResultadoNotificacionCita> lista = servicio.recibirRecordatorios(paciente, paciente);
            String ok = "Procesados: " + res.recordatoriosProgramados() + " programados, " + res.notificacionesRemitidas() + " remitidos.";
            return new RespuestaNotificaciones(paciente, null, lista, null, ok, null);
        } catch (RuntimeException ex) {
            return new RespuestaNotificaciones(paciente, null, List.of(), null, null, ex.getMessage());
        }
    }
}
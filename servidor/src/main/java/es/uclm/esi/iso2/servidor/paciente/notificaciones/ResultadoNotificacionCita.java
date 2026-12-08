package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCita;

import java.time.LocalDateTime;

/** Vista de una notificación o recordatorio de cita para cliente y servidor. */
public record ResultadoNotificacionCita(
        String idNotificacion,
        String idCita,
        String idPaciente,
        CanalNotificacion canal,
        LocalDateTime fechaHoraCita,
        LocalDateTime fechaProgramadaEnvio,
        LocalDateTime fechaEnvioReal,
        String titulo,
        String mensaje,
        String instruccionesPreparacion,
        EstadoNotificacion estado) {

    public static ResultadoNotificacionCita desde(NotificacionCita n) {
        return new ResultadoNotificacionCita(
                n.idNotificacion(), n.idCita(), n.idPaciente(), n.canal(),
                n.fechaHoraCita(), n.fechaProgramadaEnvio(), n.fechaEnvioReal(),
                n.titulo(), n.mensaje(), n.instruccionesPreparacion(), n.estado());
    }
}
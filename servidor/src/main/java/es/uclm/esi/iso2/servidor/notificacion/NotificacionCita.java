package es.uclm.esi.iso2.servidor.notificacion;

import java.time.LocalDateTime;
import java.util.Objects;

/** Recordatorio o notificación de cita remitida al paciente con las instrucciones de preparación previa (CU05). */
public record NotificacionCita(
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

    public NotificacionCita {
        Objects.requireNonNull(idNotificacion, "El identificador de la notificación es obligatorio");
        Objects.requireNonNull(idCita, "El identificador de la cita es obligatorio");
        Objects.requireNonNull(idPaciente, "El identificador del paciente es obligatorio");
        Objects.requireNonNull(canal, "El canal de notificación es obligatorio");
        Objects.requireNonNull(fechaHoraCita, "La fecha y hora de la cita es obligatoria");
        Objects.requireNonNull(fechaProgramadaEnvio, "La fecha programada de envío es obligatoria");
        Objects.requireNonNull(titulo, "El título es obligatorio");
        Objects.requireNonNull(mensaje, "El mensaje es obligatorio");
        instruccionesPreparacion = instruccionesPreparacion == null ? "" : instruccionesPreparacion;
        estado = estado == null ? EstadoNotificacion.PROGRAMADA : estado;
    }

    public NotificacionCita marcarEnviada(LocalDateTime instanteEnvio) {
        return new NotificacionCita(
                idNotificacion, idCita, idPaciente, canal, fechaHoraCita,
                fechaProgramadaEnvio, Objects.requireNonNull(instanteEnvio),
                titulo, mensaje, instruccionesPreparacion, EstadoNotificacion.ENVIADA);
    }

    public NotificacionCita marcarLeida() {
        return new NotificacionCita(
                idNotificacion, idCita, idPaciente, canal, fechaHoraCita,
                fechaProgramadaEnvio, fechaEnvioReal,
                titulo, mensaje, instruccionesPreparacion, EstadoNotificacion.LEIDA);
    }

    public NotificacionCita marcarCancelada() {
        return new NotificacionCita(
                idNotificacion, idCita, idPaciente, canal, fechaHoraCita,
                fechaProgramadaEnvio, fechaEnvioReal,
                titulo, mensaje, instruccionesPreparacion, EstadoNotificacion.CANCELADA);
    }
}
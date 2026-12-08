package es.uclm.esi.iso2.servidor.notificacion;

/** Ciclo de vida de un recordatorio o notificación de cita (CU05). */
public enum EstadoNotificacion {
    PROGRAMADA,
    ENVIADA,
    LEIDA,
    CANCELADA
}
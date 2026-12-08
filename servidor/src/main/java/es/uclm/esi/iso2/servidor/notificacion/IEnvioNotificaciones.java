package es.uclm.esi.iso2.servidor.notificacion;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Envío de un recordatorio al paciente por su canal (app móvil, correo electrónico o SMS) (CU05, D-43).
 * Es el adaptador hacia los sistemas externos de mensajería (D-04): el servicio del CU05 solo depende de esta
 * interfaz, así que la implementación simulada ({@link EnvioNotificacionesSimulado}) se cambia por la real sin
 * tocar el servicio.
 */
public interface IEnvioNotificaciones {

    /**
     * Remite la notificación al paciente por el canal de la notificación.
     *
     * @param notificacion recordatorio que se envía
     * @param destinatario ficha del paciente, con el correo y el teléfono
     * @throws IllegalStateException si el sistema externo no acepta el envío
     */
    void enviar(NotificacionCita notificacion, FichaPaciente destinatario);
}

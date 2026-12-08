package es.uclm.esi.iso2.servidor.notificacion;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Envío simulado de recordatorios (CU05, D-43): no contacta con ningún sistema externo, solo guarda cada envío
 * con la dirección a la que habría ido (identificador del paciente en la app, su correo o su teléfono), para
 * comprobarlo en los tests y en la demostración. Es seguro ante el temporizador y las peticiones web a la vez.
 */
public class EnvioNotificacionesSimulado implements IEnvioNotificaciones {

    /** Un envío hecho: la notificación y la dirección del canal. */
    public record EnvioRealizado(NotificacionCita notificacion, String direccion) {
    }

    private final List<EnvioRealizado> envios = new ArrayList<>();

    @Override
    public synchronized void enviar(NotificacionCita notificacion, FichaPaciente destinatario) {
        Objects.requireNonNull(notificacion, "La notificación es obligatoria");
        Objects.requireNonNull(destinatario, "El destinatario es obligatorio");
        envios.add(new EnvioRealizado(notificacion, direccion(notificacion.canal(), destinatario)));
    }

    /** Envíos hechos hasta ahora, en orden; la lista no se puede modificar. */
    public synchronized List<EnvioRealizado> envios() {
        return List.copyOf(envios);
    }

    private static String direccion(CanalNotificacion canal, FichaPaciente destinatario) {
        return switch (canal) {
            case APP_MOVIL -> destinatario.idPaciente();
            case CORREO_ELECTRONICO -> destinatario.correo();
            case SMS -> destinatario.telefono();
        };
    }
}

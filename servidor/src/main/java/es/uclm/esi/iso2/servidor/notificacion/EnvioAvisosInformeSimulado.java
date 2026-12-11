package es.uclm.esi.iso2.servidor.notificacion;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Envío simulado de avisos de informes (CU06, D-49): no contacta con ningún sistema externo, solo guarda cada envío
 * con la dirección a la que habría ido (identificador del paciente en la app, su correo o su teléfono), igual que
 * {@link EnvioNotificacionesSimulado} en el CU05.
 */
public class EnvioAvisosInformeSimulado implements IEnvioAvisosInforme {

    /** Un envío hecho: el aviso y la dirección del canal. */
    public record EnvioRealizado(AvisoInforme aviso, String direccion) {
    }

    private final List<EnvioRealizado> envios = new ArrayList<>();

    @Override
    public synchronized void enviar(AvisoInforme aviso, FichaPaciente destinatario) {
        Objects.requireNonNull(aviso, "El aviso es obligatorio");
        Objects.requireNonNull(destinatario, "El destinatario es obligatorio");
        envios.add(new EnvioRealizado(aviso, direccion(aviso.canal(), destinatario)));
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

package es.uclm.esi.iso2.servidor.notificacion;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Aviso al paciente de que tiene un informe disponible (CU06, D-49). Se gestiona aparte de los recordatorios de
 * citas del CU05 ({@link NotificacionCita}), como pide la issue del CU06, pero usa sus mismos canales y estados.
 *
 * <p>El aviso se crea ya enviado: si el envío falla no se guarda y el temporizador lo vuelve a intentar en la
 * siguiente pasada. Por eso solo puede estar {@link EstadoNotificacion#ENVIADA} o {@link EstadoNotificacion#LEIDA}.
 * No lleva datos clínicos: solo dice qué versión del informe se ha firmado; el contenido se lee en el CU07.</p>
 *
 * @param idAviso        identificador determinista ({@code AVISO-idInforme}), uno por versión de informe
 * @param idInforme      versión firmada del informe que se avisa
 * @param idCita         cita de la prueba informada, para enlazar con su detalle en el CU07
 * @param idSolicitud    solicitud de la prueba, para saber de qué tipo de prueba es
 * @param idPaciente     paciente destinatario
 * @param versionInforme número de versión: 1 es el primer informe; mayor que 1, una corrección
 * @param canal          canal por el que se envió
 * @param estado         ENVIADA o LEIDA
 * @param fechaEnvio     fecha y hora del envío
 */
public record AvisoInforme(
        String idAviso,
        String idInforme,
        String idCita,
        String idSolicitud,
        String idPaciente,
        int versionInforme,
        CanalNotificacion canal,
        EstadoNotificacion estado,
        LocalDateTime fechaEnvio) {

    /** Prefijo del identificador del aviso. */
    public static final String PREFIJO = "AVISO-";

    public AvisoInforme {
        Objects.requireNonNull(idAviso, "El identificador del aviso es obligatorio");
        Objects.requireNonNull(idInforme, "El informe del aviso es obligatorio");
        Objects.requireNonNull(idCita, "La cita del aviso es obligatoria");
        Objects.requireNonNull(idSolicitud, "La solicitud del aviso es obligatoria");
        Objects.requireNonNull(idPaciente, "El paciente del aviso es obligatorio");
        Objects.requireNonNull(canal, "El canal del aviso es obligatorio");
        Objects.requireNonNull(estado, "El estado del aviso es obligatorio");
        Objects.requireNonNull(fechaEnvio, "La fecha de envío del aviso es obligatoria");
        if (versionInforme < 1) {
            throw new IllegalArgumentException("La versión del informe debe ser 1 o mayor");
        }
        if (estado != EstadoNotificacion.ENVIADA && estado != EstadoNotificacion.LEIDA) {
            throw new IllegalArgumentException("Un aviso de informe solo puede estar enviado o leído");
        }
    }

    /** Aviso recién enviado de una versión firmada de un informe. */
    public static AvisoInforme enviado(String idInforme, String idCita, String idSolicitud, String idPaciente,
                                       int versionInforme, CanalNotificacion canal, LocalDateTime fechaEnvio) {
        return new AvisoInforme(identificador(idInforme), idInforme, idCita, idSolicitud, idPaciente, versionInforme,
                canal, EstadoNotificacion.ENVIADA, fechaEnvio);
    }

    /** Identificador del aviso de una versión de informe: hay como mucho un aviso por versión. */
    public static String identificador(String idInforme) {
        return PREFIJO + idInforme;
    }

    /** true si avisa de una corrección (versión mayor que 1) y no del primer informe. */
    public boolean esActualizacion() {
        return versionInforme > 1;
    }

    /** Texto que se envía por el canal. No lleva datos clínicos (D-05): solo remite al portal del paciente. */
    public String texto() {
        return esActualizacion()
                ? "Se ha actualizado uno de sus informes. Puede consultarlo en el portal del paciente."
                : "Tiene un nuevo informe disponible. Puede consultarlo en el portal del paciente.";
    }

    /** Copia del aviso marcada como leída. */
    public AvisoInforme marcarLeido() {
        return new AvisoInforme(idAviso, idInforme, idCita, idSolicitud, idPaciente, versionInforme, canal,
                EstadoNotificacion.LEIDA, fechaEnvio);
    }
}

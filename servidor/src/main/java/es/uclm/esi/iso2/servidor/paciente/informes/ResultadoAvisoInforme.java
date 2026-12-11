package es.uclm.esi.iso2.servidor.paciente.informes;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;

/**
 * Un aviso de informe disponible tal como lo ve el paciente (CU06). No trae el contenido del informe: para leerlo se
 * abre el detalle de la prueba del CU07 con {@link #idCita()}.
 *
 * @param idAviso        identificador del aviso
 * @param idInforme      versión del informe de la que se avisa
 * @param idCita         cita de la prueba, para enlazar con su detalle en el CU07
 * @param idPaciente     paciente del aviso
 * @param nombrePrueba   nombre del tipo de prueba, o un texto genérico si no se conoce
 * @param versionInforme número de versión del informe
 * @param actualizacion  true si avisa de una corrección de un informe ya firmado
 * @param canal          canal por el que se envió
 * @param fechaEnvio     fecha y hora del aviso
 * @param leido          true si el paciente ya lo ha marcado como leído
 */
public record ResultadoAvisoInforme(
        String idAviso,
        String idInforme,
        String idCita,
        String idPaciente,
        String nombrePrueba,
        int versionInforme,
        boolean actualizacion,
        CanalNotificacion canal,
        LocalDateTime fechaEnvio,
        boolean leido) {

    public ResultadoAvisoInforme {
        Objects.requireNonNull(idAviso, "El aviso es obligatorio");
        Objects.requireNonNull(idInforme, "El informe es obligatorio");
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        Objects.requireNonNull(nombrePrueba, "El nombre de la prueba es obligatorio");
        Objects.requireNonNull(canal, "El canal es obligatorio");
        Objects.requireNonNull(fechaEnvio, "La fecha del aviso es obligatoria");
    }
}

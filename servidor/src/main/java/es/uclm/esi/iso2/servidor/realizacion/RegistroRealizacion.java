package es.uclm.esi.iso2.servidor.realizacion;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Datos de la realización de una prueba que registra el médico (CU20, D-20). Está en un paquete
 * compartido porque el CU18 los usa para redactar el informe.
 *
 * @param idCita                   cita realizada
 * @param idSolicitud              solicitud de prueba de la que procede la cita
 * @param idMedico                 médico que registra la realización
 * @param fechaHora                fecha y hora en que se realizó la prueba
 * @param observaciones            observaciones e incidencias; null si no hay
 * @param preparacionConfirmada    si el médico confirmó la preparación previa del paciente
 * @param consentimientoConfirmado si el médico confirmó el consentimiento informado
 */
public record RegistroRealizacion(
        String idCita,
        String idSolicitud,
        String idMedico,
        LocalDateTime fechaHora,
        String observaciones,
        boolean preparacionConfirmada,
        boolean consentimientoConfirmado) {

    public RegistroRealizacion {
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(fechaHora, "La fecha y hora de realización es obligatoria");
    }
}

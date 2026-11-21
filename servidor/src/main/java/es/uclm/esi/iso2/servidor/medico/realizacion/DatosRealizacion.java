package es.uclm.esi.iso2.servidor.medico.realizacion;

import java.time.LocalDateTime;

/**
 * Datos que envía el cliente para registrar la realización de una prueba (CU20, D-20).
 *
 * @param idCita                   cita de la prueba realizada
 * @param fechaHora                fecha y hora en que se realizó; obligatoria y no futura
 * @param observaciones            observaciones e incidencias; opcionales, hasta 1.000 caracteres
 * @param preparacionConfirmada    el médico confirma la preparación previa del paciente
 * @param consentimientoConfirmado el médico confirma el consentimiento informado firmado
 */
public record DatosRealizacion(
        String idCita,
        LocalDateTime fechaHora,
        String observaciones,
        boolean preparacionConfirmada,
        boolean consentimientoConfirmado) {
}

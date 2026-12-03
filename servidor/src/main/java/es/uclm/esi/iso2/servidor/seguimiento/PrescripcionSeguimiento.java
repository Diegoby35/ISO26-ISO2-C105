package es.uclm.esi.iso2.servidor.seguimiento;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Prescripción de una prueba de seguimiento (CU12, D-28), vinculada al paciente, al médico responsable y
 * al tipo de prueba del catálogo. Es el plan de seguimiento, distinto de las citas concretas que dará
 * admisión (D-07): de ella se derivarán las futuras necesidades de cita.
 *
 * @param idPrescripcion      identificador asignado por el servidor
 * @param idPaciente          paciente en seguimiento
 * @param idMedicoPrescriptor médico responsable que la prescribe
 * @param codigoTipoPrueba    tipo de prueba del catálogo que se repite
 * @param motivo              motivo clínico del seguimiento
 * @param observaciones       aclaraciones del médico; vacío si no hay
 * @param periodicidad        cada cuánto se repite y cuántas veces
 * @param fechaInicio         fecha prevista de la primera revisión
 * @param fechaPrescripcion   momento en que se registró
 * @param estado              activa o finalizada
 */
public record PrescripcionSeguimiento(
        String idPrescripcion,
        String idPaciente,
        String idMedicoPrescriptor,
        String codigoTipoPrueba,
        MotivoSeguimiento motivo,
        String observaciones,
        Periodicidad periodicidad,
        LocalDate fechaInicio,
        LocalDateTime fechaPrescripcion,
        EstadoPrescripcion estado) {
}

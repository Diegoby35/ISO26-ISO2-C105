package es.uclm.esi.iso2.servidor.medico.consultainformes;

import java.time.LocalDateTime;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Fila del listado del CU19: una prueba con su informe vigente (última versión firmada, D-23).
 *
 * @param idCita           cita de la prueba
 * @param idPaciente       paciente
 * @param pacienteDeBaja   si el paciente está dado de baja (D-37): se muestra igual, marcado
 * @param fechaRealizacion fecha y hora en que se realizó la prueba (CU20)
 * @param codigoTipoPrueba código del tipo de prueba
 * @param nombreTipoPrueba nombre del tipo de prueba
 * @param modalidad        modalidad de imagen
 * @param idInforme        identificador de la versión vigente del informe
 * @param version          número de esa versión
 * @param idMedicoFirma    médico que la firmó
 * @param fechaFirma       fecha y hora de la firma
 */
public record ResumenInforme(
        String idCita,
        String idPaciente,
        boolean pacienteDeBaja,
        LocalDateTime fechaRealizacion,
        String codigoTipoPrueba,
        String nombreTipoPrueba,
        Modalidad modalidad,
        String idInforme,
        int version,
        String idMedicoFirma,
        LocalDateTime fechaFirma) {
}

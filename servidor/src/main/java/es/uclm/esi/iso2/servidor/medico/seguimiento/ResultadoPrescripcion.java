package es.uclm.esi.iso2.servidor.medico.seguimiento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;

/**
 * Prescripción de seguimiento tal y como la ve el médico (CU12). Incluye las próximas fechas previstas,
 * calculadas por el servidor, para que el cliente no tenga que deducirlas (D-17).
 *
 * @param idPrescripcion      identificador asignado
 * @param idPaciente          paciente en seguimiento
 * @param idMedicoPrescriptor médico responsable
 * @param codigoTipoPrueba    código del tipo de prueba
 * @param nombreTipoPrueba    nombre del tipo de prueba en el catálogo
 * @param motivo              motivo clínico
 * @param observaciones       aclaraciones; vacío si no hay
 * @param periodicidad        cada cuánto se repite y cuántas veces
 * @param fechaInicio         fecha de la primera revisión
 * @param fechaPrescripcion   momento en que se registró
 * @param estado              activa o finalizada
 * @param proximasFechas      próximas revisiones previstas desde hoy (como mucho tres)
 */
public record ResultadoPrescripcion(
        String idPrescripcion,
        String idPaciente,
        String idMedicoPrescriptor,
        String codigoTipoPrueba,
        String nombreTipoPrueba,
        MotivoSeguimiento motivo,
        String observaciones,
        Periodicidad periodicidad,
        LocalDate fechaInicio,
        LocalDateTime fechaPrescripcion,
        EstadoPrescripcion estado,
        List<LocalDate> proximasFechas) {

    public ResultadoPrescripcion {
        proximasFechas = List.copyOf(proximasFechas);
    }
}

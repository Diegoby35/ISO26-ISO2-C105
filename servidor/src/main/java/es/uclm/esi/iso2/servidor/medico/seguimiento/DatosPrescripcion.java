package es.uclm.esi.iso2.servidor.medico.seguimiento;

import java.time.LocalDate;

import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

/**
 * Datos que envía el cliente al prescribir una prueba de seguimiento (CU12). Los valores que el cliente no
 * entiende llegan como null y los rechaza el servidor (D-13).
 *
 * @param idPaciente       paciente en seguimiento
 * @param codigoTipoPrueba código del tipo de prueba en el catálogo
 * @param motivo           motivo clínico del seguimiento
 * @param observaciones    aclaraciones; opcional salvo con el motivo OTRO
 * @param intervalo        unidades entre dos revisiones
 * @param unidad           semanas o meses
 * @param numeroRevisiones total de revisiones; null si es indefinido
 * @param fechaInicio      fecha prevista de la primera revisión
 */
public record DatosPrescripcion(
        String idPaciente,
        String codigoTipoPrueba,
        MotivoSeguimiento motivo,
        String observaciones,
        Integer intervalo,
        UnidadPeriodicidad unidad,
        Integer numeroRevisiones,
        LocalDate fechaInicio) {
}

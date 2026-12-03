package es.uclm.esi.iso2.servidor.necesidadcita;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Necesidad de cita de una revisión de seguimiento (CU13, D-34): lo que el sistema genera cuando vence una
 * revisión de una prescripción (CU12) y admisión debe asignar. No es una {@code Cita}: no tiene hora, sala ni
 * médico hasta que se asigne (D-07). Conserva el origen (prescripción) y el paciente.
 *
 * @param idNecesidad       identificador determinista: prescripción y número de revisión, así no se duplica
 * @param idPrescripcion    prescripción de seguimiento de la que procede
 * @param idPaciente        paciente en seguimiento
 * @param codigoTipoPrueba  tipo de prueba del catálogo que hay que repetir
 * @param numeroRevision    revisión de la prescripción a la que corresponde, desde 1
 * @param fechaPrevista     fecha en la que tocaba la revisión según la periodicidad
 * @param fechaGeneracion   momento en que el sistema la generó
 * @param estado            pendiente de asignación o asignada
 */
public record NecesidadCita(
        String idNecesidad,
        String idPrescripcion,
        String idPaciente,
        String codigoTipoPrueba,
        int numeroRevision,
        LocalDate fechaPrevista,
        LocalDateTime fechaGeneracion,
        EstadoNecesidadCita estado) {

    public NecesidadCita {
        obligatorio(idNecesidad, "El identificador de la necesidad es obligatorio.");
        obligatorio(idPrescripcion, "La prescripción de origen es obligatoria.");
        obligatorio(idPaciente, "El paciente es obligatorio.");
        obligatorio(codigoTipoPrueba, "El tipo de prueba es obligatorio.");
        if (numeroRevision < 1) {
            throw new IllegalArgumentException("El número de revisión empieza en 1.");
        }
        if (fechaPrevista == null || fechaGeneracion == null || estado == null) {
            throw new IllegalArgumentException("La fecha prevista, la de generación y el estado son obligatorios.");
        }
    }

    /** Identificador que corresponde a una revisión de una prescripción: es el que evita duplicados. */
    public static String idPara(String idPrescripcion, int numeroRevision) {
        return idPrescripcion + "-R" + numeroRevision;
    }

    /** Copia con el estado cambiado, para que admisión la marque asignada. */
    public NecesidadCita conEstado(EstadoNecesidadCita nuevoEstado) {
        return new NecesidadCita(idNecesidad, idPrescripcion, idPaciente, codigoTipoPrueba, numeroRevision,
                fechaPrevista, fechaGeneracion, nuevoEstado);
    }

    private static void obligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
    }
}

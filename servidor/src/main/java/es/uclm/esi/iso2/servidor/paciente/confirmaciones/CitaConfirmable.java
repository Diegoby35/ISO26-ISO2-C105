package es.uclm.esi.iso2.servidor.paciente.confirmaciones;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Cita pendiente en la agenda del CU02, con su confirmación. Solo lleva datos de planificación, ninguna
 * información clínica (D-05).
 *
 * @param idCita       cita
 * @param fechaHora    fecha y hora de la cita
 * @param tipo         consulta o prueba diagnóstica
 * @param lugar        médico de la consulta o sala o equipo de la prueba (el sistema no tiene centros, D-41)
 * @param estado       programada o reprogramada
 * @param confirmadaEn momento en que el paciente la confirmó, o null si está pendiente de confirmar
 */
public record CitaConfirmable(
        String idCita,
        LocalDateTime fechaHora,
        TipoCita tipo,
        String lugar,
        EstadoCita estado,
        LocalDateTime confirmadaEn) {

    public CitaConfirmable {
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(fechaHora, "La fecha de la cita es obligatoria");
        Objects.requireNonNull(tipo, "El tipo de cita es obligatorio");
        Objects.requireNonNull(lugar, "El lugar es obligatorio");
        Objects.requireNonNull(estado, "El estado de la cita es obligatorio");
    }

    /** @return true si el paciente ya la ha confirmado */
    public boolean confirmada() {
        return confirmadaEn != null;
    }
}

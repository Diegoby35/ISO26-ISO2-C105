package es.uclm.esi.iso2.servidor.paciente.incidencias;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Cita del paciente sobre la que puede comunicar una incidencia (CU08). Solo lleva datos de planificación, ninguna
 * información clínica (D-05).
 *
 * @param idCita    cita
 * @param fechaHora fecha y hora de la cita
 * @param tipo      consulta o prueba diagnóstica
 * @param lugar     médico de la consulta o sala o equipo de la prueba
 * @param estado    estado de la cita
 */
public record CitaIncidencia(String idCita, LocalDateTime fechaHora, TipoCita tipo, String lugar, EstadoCita estado) {

    public CitaIncidencia {
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(fechaHora, "La fecha de la cita es obligatoria");
        Objects.requireNonNull(tipo, "El tipo de cita es obligatorio");
        Objects.requireNonNull(lugar, "El lugar es obligatorio");
        Objects.requireNonNull(estado, "El estado de la cita es obligatorio");
    }
}

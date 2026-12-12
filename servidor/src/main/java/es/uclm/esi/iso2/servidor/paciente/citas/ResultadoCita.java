package es.uclm.esi.iso2.servidor.paciente.citas;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Una cita en la consulta del CU01. Solo lleva lo que el paciente necesita para acudir: fecha y hora, lugar,
 * tipo de prueba y estado. Ninguna información clínica (D-05).
 *
 * @param idCita     cita
 * @param fechaHora  fecha y hora de la cita
 * @param tipo       consulta o prueba diagnóstica
 * @param tipoPrueba nombre de la prueba en el catálogo, "Consulta médica" o un texto genérico si no se conoce
 * @param lugar      sala o equipo de la prueba, o médico de la consulta (el sistema no tiene centros, D-41)
 * @param estado     estado de la cita
 * @param confirmada true si el paciente la ha confirmado y la confirmación sigue valiendo (CU02, D-45)
 */
public record ResultadoCita(
        String idCita,
        LocalDateTime fechaHora,
        TipoCita tipo,
        String tipoPrueba,
        String lugar,
        EstadoCita estado,
        boolean confirmada) {

    public ResultadoCita {
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(fechaHora, "La fecha de la cita es obligatoria");
        Objects.requireNonNull(tipo, "El tipo de cita es obligatorio");
        Objects.requireNonNull(tipoPrueba, "El tipo de prueba es obligatorio");
        Objects.requireNonNull(lugar, "El lugar es obligatorio");
        Objects.requireNonNull(estado, "El estado de la cita es obligatorio");
    }

    /** Cita sin confirmar. */
    public ResultadoCita(String idCita, LocalDateTime fechaHora, TipoCita tipo, String tipoPrueba, String lugar,
                         EstadoCita estado) {
        this(idCita, fechaHora, tipo, tipoPrueba, lugar, estado, false);
    }
}

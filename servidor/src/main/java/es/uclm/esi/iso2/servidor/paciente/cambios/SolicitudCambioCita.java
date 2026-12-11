package es.uclm.esi.iso2.servidor.paciente.cambios;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Petición del paciente para cambiar una cita (CU03, D-48). Se guarda aparte de la cita, que no cambia, y aparte de
 * las cancelaciones (CU04, CU26), para conservar la demanda del paciente.
 *
 * @param id            identificador de la solicitud
 * @param idCita        cita que quiere cambiar
 * @param idPaciente    paciente que la pide (el dueño de la cita)
 * @param fechaHoraCita fecha y hora de la cita cuando lo pidió
 * @param motivo        motivo del cambio
 * @param preferencias  nuevas opciones preferidas, en orden de preferencia (al menos una)
 * @param registradaEn  momento de la solicitud
 * @param estado        estado de la solicitud
 */
public record SolicitudCambioCita(
        String id,
        String idCita,
        String idPaciente,
        LocalDateTime fechaHoraCita,
        String motivo,
        List<PreferenciaCambio> preferencias,
        LocalDateTime registradaEn,
        EstadoSolicitudCambio estado) {

    public SolicitudCambioCita {
        Objects.requireNonNull(id, "El identificador es obligatorio");
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        Objects.requireNonNull(fechaHoraCita, "La fecha de la cita es obligatoria");
        Objects.requireNonNull(motivo, "El motivo es obligatorio");
        preferencias = List.copyOf(preferencias);
        Objects.requireNonNull(registradaEn, "El momento de la solicitud es obligatorio");
        Objects.requireNonNull(estado, "El estado es obligatorio");
    }
}

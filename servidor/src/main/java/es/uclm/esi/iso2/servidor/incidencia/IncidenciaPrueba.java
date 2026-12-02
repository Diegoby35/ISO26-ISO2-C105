package es.uclm.esi.iso2.servidor.incidencia;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Incidencia ocurrida durante una prueba diagnóstica, registrada por un médico (CU21, D-35). Es inmutable y
 * solo guarda el identificador de la cita: el paciente, la solicitud y el tipo de prueba se leen de la cita y de
 * su solicitud (D-10), para no tener copias que puedan contradecirse.
 *
 * @param idIncidencia  identificador que asigna el repositorio
 * @param idCita        cita de la prueba a la que se asocia
 * @param idMedico      médico que la registra (autor)
 * @param fechaRegistro momento en que se registra, según el reloj del servidor
 * @param tipo          técnica, clínica o del paciente
 * @param gravedad      gravedad de la incidencia
 * @param descripcion   qué ocurrió
 */
public record IncidenciaPrueba(
        String idIncidencia,
        String idCita,
        String idMedico,
        LocalDateTime fechaRegistro,
        TipoIncidencia tipo,
        GravedadIncidencia gravedad,
        String descripcion) {

    public IncidenciaPrueba {
        Objects.requireNonNull(idIncidencia, "El identificador de la incidencia es obligatorio");
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(idMedico, "El autor es obligatorio");
        Objects.requireNonNull(fechaRegistro, "La fecha de registro es obligatoria");
        Objects.requireNonNull(tipo, "El tipo es obligatorio");
        Objects.requireNonNull(gravedad, "La gravedad es obligatoria");
        Objects.requireNonNull(descripcion, "La descripción es obligatoria");
    }
}

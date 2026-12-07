package es.uclm.esi.iso2.servidor.paciente.historial;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Una prueba realizada en el historial del paciente (CU07). Solo lleva lo que el paciente puede ver: qué prueba
 * es, cuándo se hizo y si ya tiene el resultado. No lleva salas, médicos ni observaciones internas (D-05).
 *
 * @param idCita             cita de la prueba, para abrir su detalle
 * @param nombrePrueba       nombre del tipo de prueba en el catálogo, o un texto genérico si no se conoce
 * @param modalidad          modalidad de imagen (por ejemplo, ECOGRAFIA), o null si no se conoce
 * @param fechaRealizacion   fecha y hora en que se realizó
 * @param informeDisponible  true si ya hay un informe firmado
 */
public record ResultadoPruebaRealizada(
        String idCita,
        String nombrePrueba,
        String modalidad,
        LocalDateTime fechaRealizacion,
        boolean informeDisponible) {

    public ResultadoPruebaRealizada {
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(nombrePrueba, "El nombre de la prueba es obligatorio");
        Objects.requireNonNull(fechaRealizacion, "La fecha de realización es obligatoria");
    }
}

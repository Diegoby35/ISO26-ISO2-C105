package es.uclm.esi.iso2.servidor.paciente.seguimiento;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Revisión pendiente de un seguimiento con su fecha estimada (CU10, D-44). Es una previsión calculada con la
 * periodicidad de la prescripción, no una cita: la fecha concreta la fija admisión al citarla (D-07).
 *
 * @param numero        número de la revisión dentro del seguimiento, empezando en 1
 * @param fechaEstimada fecha prevista de la revisión
 */
public record RevisionPrevista(int numero, LocalDate fechaEstimada) {

    public RevisionPrevista {
        if (numero < 1) {
            throw new IllegalArgumentException("El número de la revisión empieza en 1.");
        }
        Objects.requireNonNull(fechaEstimada, "La fecha estimada es obligatoria");
    }
}

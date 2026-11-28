package es.uclm.esi.iso2.servidor.seguimiento;

import java.time.LocalDate;

/** Unidad en la que se expresa el intervalo entre revisiones de un seguimiento (CU12, D-28). */
public enum UnidadPeriodicidad {
    SEMANAS,
    MESES;

    /** Fecha que resulta de sumar {@code cantidad} unidades a {@code fecha}. */
    public LocalDate sumar(LocalDate fecha, long cantidad) {
        return this == SEMANAS ? fecha.plusWeeks(cantidad) : fecha.plusMonths(cantidad);
    }
}

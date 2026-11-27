package es.uclm.esi.iso2.servidor.seguimiento;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Periodicidad explícita de un seguimiento (CU12, D-07, D-28): cada cuánto se repite la prueba y, si se
 * sabe, cuántas revisiones hay en total. Se comprueba al construirla, para que no pueda existir una
 * periodicidad incoherente.
 *
 * @param intervalo        número de unidades entre dos revisiones, de 1 a {@value #INTERVALO_MAXIMO}
 * @param unidad           semanas o meses
 * @param numeroRevisiones total de revisiones, de 1 a {@value #REVISIONES_MAXIMAS}; null si es indefinido
 */
public record Periodicidad(int intervalo, UnidadPeriodicidad unidad, Integer numeroRevisiones) {

    public static final int INTERVALO_MAXIMO = 60;
    public static final int REVISIONES_MAXIMAS = 20;

    public Periodicidad {
        if (unidad == null) {
            throw new IllegalArgumentException("La unidad de la periodicidad es obligatoria (semanas o meses).");
        }
        if (intervalo < 1 || intervalo > INTERVALO_MAXIMO) {
            throw new IllegalArgumentException(
                    "El intervalo de la periodicidad debe estar entre 1 y " + INTERVALO_MAXIMO + ".");
        }
        if (numeroRevisiones != null && (numeroRevisiones < 1 || numeroRevisiones > REVISIONES_MAXIMAS)) {
            throw new IllegalArgumentException("El número de revisiones debe estar entre 1 y "
                    + REVISIONES_MAXIMAS + ", o quedar sin indicar.");
        }
    }

    /** True si el seguimiento no tiene un número de revisiones fijado. */
    public boolean esIndefinida() {
        return numeroRevisiones == null;
    }

    /**
     * Fechas previstas de las revisiones a partir de {@code desde} (incluida), empezando el seguimiento en
     * {@code inicio}: la revisión k (desde 0) cae en {@code inicio + k * intervalo}. Sirve para derivar las
     * futuras necesidades de cita sin crearlas todavía (D-07).
     *
     * @param inicio fecha de la primera revisión
     * @param desde  fecha a partir de la que interesan las revisiones
     * @param maximo cuántas fechas devolver como mucho
     * @return fechas en orden; vacía si el seguimiento ya terminó o {@code maximo} es 0
     */
    public List<LocalDate> fechasPrevistas(LocalDate inicio, LocalDate desde, int maximo) {
        Objects.requireNonNull(inicio);
        Objects.requireNonNull(desde);
        List<LocalDate> fechas = new ArrayList<>();
        long k = primeraRevisionDesde(inicio, desde);
        while (fechas.size() < maximo && (esIndefinida() || k < numeroRevisiones)) {
            fechas.add(unidad.sumar(inicio, k * intervalo));
            k++;
        }
        return List.copyOf(fechas);
    }

    /** Índice de la primera revisión que cae en {@code desde} o después. */
    private long primeraRevisionDesde(LocalDate inicio, LocalDate desde) {
        long k = 0;
        while (unidad.sumar(inicio, k * intervalo).isBefore(desde)) {
            k++;
        }
        return k;
    }
}

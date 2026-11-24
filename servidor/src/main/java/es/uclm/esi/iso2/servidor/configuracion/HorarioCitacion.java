package es.uclm.esi.iso2.servidor.configuracion;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Horario de citación del servicio (CU32, D-25): días de la semana y franja horaria en los que el
 * administrativo puede dar cita (CU25). Es inmutable; para cambiarlo, el administrador guarda uno nuevo.
 *
 * @param diasLaborables días en los que se cita; al menos uno
 * @param apertura       primera hora en la que puede empezar una cita (incluida)
 * @param cierre         hora a partir de la cual ya no se cita (excluida); posterior a la apertura
 */
public record HorarioCitacion(Set<DayOfWeek> diasLaborables, LocalTime apertura, LocalTime cierre) {

    public HorarioCitacion {
        if (diasLaborables == null || diasLaborables.isEmpty()) {
            throw new IllegalArgumentException("El horario de citación necesita al menos un día laborable.");
        }
        if (apertura == null || cierre == null) {
            throw new IllegalArgumentException("Las horas de apertura y de cierre son obligatorias.");
        }
        if (!apertura.isBefore(cierre)) {
            throw new IllegalArgumentException("La hora de apertura debe ser anterior a la de cierre.");
        }
        diasLaborables = Set.copyOf(diasLaborables);
    }

    /** Horario que no restringe nada: todos los días, a cualquier hora. Es el que tiene el CU25 si no se le indica otro. */
    public static HorarioCitacion sinRestricciones() {
        return new HorarioCitacion(EnumSet.allOf(DayOfWeek.class), LocalTime.MIN, LocalTime.MAX);
    }

    /** Horario de ejemplo ficticio (D-08): de lunes a viernes, de 8:00 a 20:00. */
    public static HorarioCitacion deEjemplo() {
        return new HorarioCitacion(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                LocalTime.of(8, 0), LocalTime.of(20, 0));
    }

    /** Si una cita puede empezar en ese momento: día laborable y hora dentro de la franja (cierre excluido). */
    public boolean permite(LocalDateTime fechaHora) {
        Objects.requireNonNull(fechaHora);
        LocalTime hora = fechaHora.toLocalTime();
        if (cierre.equals(LocalTime.MAX)) {
            // Sin cierre real: incluye el último instante del día
            return diasLaborables.contains(fechaHora.getDayOfWeek()) && !hora.isBefore(apertura);
        }
        return diasLaborables.contains(fechaHora.getDayOfWeek()) && !hora.isBefore(apertura) && hora.isBefore(cierre);
    }
}

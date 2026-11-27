package es.uclm.esi.iso2.servidor.administrador.configuracion;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

/**
 * Nuevo horario de citación que propone el administrador (CU32). Lo valida el servidor.
 *
 * @param diasLaborables días en los que se puede dar cita
 * @param apertura       primera hora de cita (incluida)
 * @param cierre         hora a partir de la cual ya no se cita (excluida)
 */
public record DatosHorarioCitacion(Set<DayOfWeek> diasLaborables, LocalTime apertura, LocalTime cierre) {
}

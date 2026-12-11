package es.uclm.esi.iso2.servidor.paciente.cambios;

import java.time.LocalDate;

/**
 * Una nueva opción preferida para la cita (CU03, CA2): un día y una franja. El servicio comprueba que vengan los
 * dos y que el día sea posterior a hoy; aquí no se valida para poder devolver un error claro al paciente.
 *
 * @param fecha  día preferido
 * @param franja mañana, tarde o cualquier hora
 */
public record PreferenciaCambio(LocalDate fecha, FranjaHoraria franja) {
}

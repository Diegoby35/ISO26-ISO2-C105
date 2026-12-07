package es.uclm.esi.iso2.servidor.administracion.bajas;

import java.time.LocalDate;

/**
 * Paciente que se va a dar de baja o que se acaba de dar de baja (CU24).
 *
 * @param paciente  datos para identificar al paciente
 * @param fechaBaja día de la baja; null mientras se pide la confirmación
 * @param motivo    motivo de la baja; null mientras se pide la confirmación
 * @param aviso     mensaje para mostrar tras la baja; null en la confirmación
 */
public record ResultadoBajaPaciente(ResumenPaciente paciente, LocalDate fechaBaja, String motivo, String aviso) {
}

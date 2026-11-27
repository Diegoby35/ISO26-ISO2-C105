package es.uclm.esi.iso2.servidor.agenda;

/**
 * Situación de un hueco de una agenda de realización (D-14).
 * <ul>
 *   <li>LIBRE: se puede citar en él.</li>
 *   <li>BLOQUEADO: el médico responsable lo ha reservado o cerrado (urgencias, mantenimiento...).</li>
 *   <li>OCUPADO: ya hay una cita activa en la sala/equipo a esa hora (dato del CU25).</li>
 * </ul>
 */
public enum EstadoHueco {
    LIBRE,
    BLOQUEADO,
    OCUPADO
}

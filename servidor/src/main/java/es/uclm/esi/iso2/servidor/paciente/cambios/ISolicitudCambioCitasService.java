package es.uclm.esi.iso2.servidor.paciente.cambios;

/**
 * CU03 - Solicitud de cambio de citas programadas (RF03). El paciente elige una de sus citas pendientes, indica el
 * motivo y una o varias opciones preferidas (día y franja) y envía la petición. La cita no cambia: la solicitud
 * queda registrada como pendiente para que la gestione Admisión, y el paciente puede consultar su estado (D-48).
 *
 * <p>El paciente se identifica con su propio identificador (SSO simulado, D-39), así que solo puede ver sus citas
 * y pedir cambios de ellas. Excepciones estándar: {@link SecurityException} si el usuario no es un paciente o la
 * cita no es suya, {@link IllegalArgumentException} si faltan datos o no son válidos e
 * {@link IllegalStateException} si la cita ya no se puede cambiar o ya tiene una solicitud pendiente.</p>
 */
public interface ISolicitudCambioCitasService {

    /**
     * Citas pendientes del paciente y sus solicitudes de cambio con su estado.
     *
     * @param idPaciente paciente que consulta (es el usuario de la petición)
     * @return agenda del paciente
     */
    ResultadoAgendaCambios consultarAgenda(String idPaciente);

    /**
     * Registra la petición de cambio de una cita, sin cambiarla.
     *
     * @param idPaciente paciente que la pide (es el usuario de la petición)
     * @param datos      cita, motivo y opciones preferidas
     * @return la solicitud registrada como pendiente, con el aviso para el paciente
     */
    ResultadoSolicitudCambio solicitarCambio(String idPaciente, DatosSolicitudCambio datos);
}

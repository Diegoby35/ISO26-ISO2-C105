package es.uclm.esi.iso2.servidor.paciente.cancelaciones;

/**
 * CU04 - Solicitud de cancelación de citas programadas (RF04). El paciente ve sus citas pendientes, elige una,
 * indica el motivo y solicita cancelarla. La solicitud se resuelve en el momento: la cita pasa a
 * {@code CANCELADA}, su hueco queda libre y la solicitud queda finalizada en la agenda del paciente (D-39).
 *
 * <p>El paciente se identifica con su propio identificador (SSO simulado, D-38), así que solo puede ver y
 * cancelar sus citas. Excepciones estándar: {@link SecurityException} si el usuario no es un paciente o la
 * cita no es suya, {@link IllegalArgumentException} si faltan datos y {@link IllegalStateException} si la cita
 * ya no se puede cancelar.</p>
 */
public interface ICancelacionCitasPacienteService {

    /**
     * Agenda del paciente: sus citas pendientes, de la más próxima a la más lejana, y sus citas canceladas
     * (solicitudes finalizadas), de la más reciente a la más antigua.
     *
     * @param idPaciente paciente que consulta (es el usuario de la petición)
     * @return agenda del paciente
     */
    ResultadoAgendaPaciente consultarAgenda(String idPaciente);

    /**
     * Solicita la cancelación de una cita del paciente.
     *
     * @param idPaciente paciente que la solicita (es el usuario de la petición)
     * @param datos      cita y motivo
     * @return la solicitud ya finalizada, con el aviso para el paciente
     */
    ResultadoSolicitudCancelacion solicitarCancelacion(String idPaciente, DatosSolicitudCancelacion datos);
}

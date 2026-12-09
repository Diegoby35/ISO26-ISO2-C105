package es.uclm.esi.iso2.servidor.paciente.confirmaciones;

import java.util.List;

/**
 * CU02 - Confirmación de citas programadas (RF02). El paciente ve sus citas pendientes, elige una o varias y
 * las confirma. La confirmación queda registrada con la cita (D-45) y la agenda la muestra como confirmada,
 * aquí y en la consulta de citas del CU01.
 *
 * <p>El paciente se identifica con su propio identificador (SSO simulado, D-39), así que solo puede ver y
 * confirmar sus citas. Excepciones estándar: {@link SecurityException} si el usuario no es un paciente o alguna
 * cita no es suya, {@link IllegalArgumentException} si no elige ninguna cita e {@link IllegalStateException} si
 * alguna ya no se puede confirmar. Si una sola falla, no se confirma ninguna.</p>
 */
public interface IConfirmacionCitasService {

    /**
     * Citas pendientes del paciente, de la más próxima a la más lejana, con su confirmación.
     *
     * @param idPaciente paciente que consulta (es el usuario de la petición)
     * @return agenda del paciente
     */
    ResultadoAgendaConfirmaciones consultarAgenda(String idPaciente);

    /**
     * Confirma las citas elegidas. Todas o ninguna.
     *
     * @param idPaciente paciente que confirma (es el usuario de la petición)
     * @param idsCitas   citas que quiere confirmar (una o varias; se ignoran las repetidas y las vacías)
     * @return las citas confirmadas y la agenda actualizada
     */
    ResultadoConfirmacion confirmar(String idPaciente, List<String> idsCitas);
}

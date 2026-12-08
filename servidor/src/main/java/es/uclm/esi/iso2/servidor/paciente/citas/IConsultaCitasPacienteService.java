package es.uclm.esi.iso2.servidor.paciente.citas;

/**
 * CU01 - Consulta de citas programadas (RF01, issues #58, #78 y #77, D-41). El paciente consulta desde su
 * perfil el listado completo de sus citas, con la fecha, la hora, el lugar, el tipo de prueba y el estado de
 * cada una, separadas en próximas, realizadas y otras (canceladas o pasadas sin realizar).
 *
 * <p>El paciente se identifica con su propio identificador (SSO simulado, D-39), así que solo ve sus citas.
 * Excepciones estándar: {@link SecurityException} si el usuario no es un paciente e
 * {@link IllegalArgumentException} si el filtro no es válido.</p>
 */
public interface IConsultaCitasPacienteService {

    /**
     * Citas del paciente que cumplen el filtro.
     *
     * @param idPaciente paciente que consulta (es el usuario de la petición)
     * @param filtro     filtro por fechas, tipo y estado; null o {@link FiltroCitas#todas()} para verlas todas
     * @return las citas del paciente, separadas en próximas, realizadas y otras
     */
    ResultadoCitasProgramadas consultarCitas(String idPaciente, FiltroCitas filtro);
}

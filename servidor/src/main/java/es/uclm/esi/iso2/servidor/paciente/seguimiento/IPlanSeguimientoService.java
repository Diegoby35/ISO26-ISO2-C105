package es.uclm.esi.iso2.servidor.paciente.seguimiento;

/**
 * CU10 - Acceso a información sobre pruebas de seguimiento y revisiones periódicas (RF10). El paciente consulta
 * su plan de seguimiento: las pruebas que su médico le ha prescrito de forma periódica (CU12, D-28), con su
 * objetivo, su frecuencia, las indicaciones para prepararlas y la fecha estimada de cada revisión pendiente
 * (D-44).
 *
 * <p>La consulta solo lee: no cambia la prescripción ni genera citas. El paciente se identifica con su propio
 * identificador (SSO simulado), así que solo ve su plan. Excepción estándar: {@link SecurityException} si el
 * usuario no es un paciente.</p>
 */
public interface IPlanSeguimientoService {

    /**
     * Plan de seguimiento del paciente: primero los seguimientos activos y después los finalizados.
     *
     * @param idPaciente paciente que consulta (es el usuario de la petición)
     * @return plan del paciente; vacío si no tiene pruebas de seguimiento
     */
    ResultadoPlanSeguimiento consultarPlan(String idPaciente);
}

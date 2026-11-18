package es.uclm.esi.iso2.servidor.medico.agendas;

/**
 * Contrato del servidor para el CU17 - Consulta de agendas de realización disponibles (issues #54 y #110).
 *
 * <p>Es una operación de solo lectura: lista las agendas no realizadas de hoy en adelante que cumplen
 * los filtros, con la disponibilidad de cada hueco. Nunca modifica agendas ni citas (D-18). La gestión
 * de una agenda concreta (bloquear o desbloquear huecos) es del CU16 (D-16).
 */
public interface IConsultaAgendasService {

    /**
     * Agendas de realización disponibles que cumplen los filtros.
     *
     * @param idMedico médico autenticado que hace la petición
     * @param datos    filtros de la consulta; los campos vacíos no filtran
     * @return agendas ordenadas por fecha y hora, cada una con sus huecos; vacío si no hay ninguna
     * @throws SecurityException        si el usuario no es un médico autorizado (se comprueba antes
     *                                  que los filtros)
     * @throws IllegalArgumentException si faltan los datos, la fecha desde es anterior a hoy o
     *                                  posterior a la fecha hasta, o el tipo de prueba no está en el
     *                                  catálogo
     */
    ResultadoConsultaAgendas consultarAgendas(String idMedico, DatosConsultaAgendas datos);
}

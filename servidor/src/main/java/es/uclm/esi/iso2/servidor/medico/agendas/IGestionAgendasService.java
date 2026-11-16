package es.uclm.esi.iso2.servidor.medico.agendas;

/**
 * Contrato del servidor para el CU16 - Gestión de agendas de realización disponibles (issue #53).
 *
 * <p>Parte de una agenda concreta: cualquier médico autorizado puede ver su detalle, pero solo su médico
 * responsable puede cambiar su disponibilidad (bloquear o desbloquear huecos), y solo mientras la agenda
 * no se haya realizado (D-14). El listado de agendas con filtros es del CU17 (D-16).
 */
public interface IGestionAgendasService {

    /**
     * Detalle de una agenda no realizada.
     *
     * @throws SecurityException        si el usuario no es un médico autorizado
     * @throws IllegalArgumentException si la agenda no existe
     * @throws IllegalStateException    si la agenda ya se ha realizado
     */
    ResultadoAgenda consultarAgenda(String idMedico, String idAgenda);

    /**
     * Bloquea un hueco libre para que no se cite en él.
     *
     * @param idMedico médico autenticado que hace la petición
     * @param datos    agenda, hora del hueco y motivo del bloqueo
     * @return la agenda actualizada
     * @throws SecurityException        si el usuario no es médico o no es el responsable de la agenda
     * @throws IllegalArgumentException si faltan datos, la agenda no existe, es de un día pasado o la
     *                                  hora no es de un hueco
     * @throws IllegalStateException    si la agenda está realizada o el hueco ya está bloqueado u
     *                                  ocupado por una cita
     */
    ResultadoAgenda bloquearHueco(String idMedico, DatosHueco datos);

    /**
     * Vuelve a dejar libre un hueco bloqueado.
     *
     * @param idMedico médico autenticado que hace la petición
     * @param datos    agenda y hora del hueco (el motivo se ignora)
     * @return la agenda actualizada
     * @throws SecurityException        si el usuario no es médico o no es el responsable de la agenda
     * @throws IllegalArgumentException si faltan datos, la agenda no existe, es de un día pasado o la
     *                                  hora no es de un hueco
     * @throws IllegalStateException    si la agenda está realizada o el hueco no estaba bloqueado
     */
    ResultadoAgenda desbloquearHueco(String idMedico, DatosHueco datos);
}

package es.uclm.esi.iso2.servidor.administracion.huecos;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Contrato de servicio del servidor para el CU30 - Gestión de huecos en la agenda.
 * <p>
 * Permite al personal administrativo consultar huecos libres en agendas de realización
 * (destacando los liberados por cancelación) y asignar manualmente una entrada activa
 * de la lista de espera de forma asistida y consistente.
 */
public interface IGestionHuecosAgendaService {

    /**
     * Consulta los huecos libres futuros de las agendas de realización y las entradas activas
     * de lista de espera ordenadas por prioridad y llegada (filtradas opcionalmente por modalidad).
     * Cada hueco incluye sugerencias cuya solicitud sigue pendiente y cuyo paciente no tiene
     * conflicto de citas en ese horario.
     *
     * @param idAdministrativo identificador del usuario administrativo
     * @param modalidadFiltro modalidad opcional para filtrar huecos y entradas (null para todas)
     * @return huecos libres con sus sugerencias elegibles y entradas activas de lista de espera
     * @throws SecurityException si el usuario no posee credencial administrativa
     */
    ResultadoHuecosAgenda consultarHuecosDisponibles(String idAdministrativo, Modalidad modalidadFiltro);

    /**
     * Asigna manualmente una entrada activa de la lista de espera a un hueco libre de una agenda.
     * Revalida disponibilidad, crea la cita, marca la solicitud como CITADA y retira la entrada.
     *
     * @param idAdministrativo identificador del usuario administrativo
     * @param datos datos del hueco seleccionado y la entrada de lista de espera
     * @return detalle de la cita generada y de la entrada retirada
     * @throws SecurityException si el usuario no posee credencial administrativa
     * @throws IllegalArgumentException si faltan datos o no existen la agenda, el hueco, la entrada o la solicitud
     * @throws IllegalStateException si la agenda está realizada, el hueco está bloqueado/ocupado/pasado,
     *                               la entrada no está activa, la modalidad es incompatible o hay conflicto de cita
     */
    ResultadoAsignacionHueco asignarHueco(String idAdministrativo, DatosAsignarHueco datos);
}

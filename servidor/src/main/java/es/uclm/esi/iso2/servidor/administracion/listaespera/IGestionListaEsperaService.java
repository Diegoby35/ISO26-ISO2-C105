package es.uclm.esi.iso2.servidor.administracion.listaespera;

/**
 * Contrato de servicio del servidor para el CU28 - Gestión de la lista de espera.
 * <p>
 * Permite al personal administrativo autorizado consultar la lista de espera ordenada
 * por prioridad y orden de llegada, incluir nuevas solicitudes elegibles y retirar entradas
 * activas, de forma desacoplada respecto a la agenda diaria y las citas (D-29).
 */
public interface IGestionListaEsperaService {

    /**
     * Consulta las entradas activas de la lista de espera ordenadas por prioridad
     * (de mayor a menor urgencia) y, a igualdad de prioridad, por orden de inclusión.
     *
     * @param idAdministrativo identificador del usuario administrativo
     * @param filtro criterios de filtrado opcionales (o null para no filtrar)
     * @return lista ordenada de entradas que cumplen el filtro
     * @throws SecurityException si el usuario no posee credencial administrativa
     */
    ResultadoListaEspera consultarListaEspera(String idAdministrativo, DatosFiltroListaEspera filtro);

    /**
     * Añade una solicitud diagnóstica en estado PENDIENTE a la lista de espera de un paciente.
     *
     * @param idAdministrativo identificador del usuario administrativo
     * @param datos datos de alta en la lista de espera
     * @return detalle de la entrada registrada
     * @throws SecurityException si el usuario no posee credencial administrativa
     * @throws IllegalArgumentException si faltan campos obligatorios, no existe el paciente o la solicitud,
     *                                  o la solicitud no pertenece al paciente
     * @throws IllegalStateException si la solicitud no está en estado PENDIENTE o ya tiene entrada activa
     */
    ResultadoEntradaListaEspera anadirEntrada(String idAdministrativo, DatosAltaListaEspera datos);

    /**
     * Retira de forma lógica una entrada activa de la lista de espera sin modificar citas ni agendas.
     *
     * @param idAdministrativo identificador del usuario administrativo
     * @param idEntrada identificador de la entrada a retirar
     * @return detalle de la entrada retirada
     * @throws SecurityException si el usuario no posee credencial administrativa
     * @throws IllegalArgumentException si falta el id o la entrada no existe
     * @throws IllegalStateException si la entrada ya estaba retirada
     */
    ResultadoEntradaListaEspera retirarEntrada(String idAdministrativo, String idEntrada);
}

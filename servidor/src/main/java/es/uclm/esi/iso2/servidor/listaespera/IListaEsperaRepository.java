package es.uclm.esi.iso2.servidor.listaespera;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio compartido de entradas de la lista de espera diagnóstica (CU28, D-29).
 */
public interface IListaEsperaRepository {

    /** Guarda o actualiza una entrada en la lista de espera. */
    void guardar(EntradaListaEspera entrada);

    /** Busca una entrada por su identificador único. */
    Optional<EntradaListaEspera> buscarPorId(String idEntrada);

    /** Busca una entrada activa asociada a una solicitud diagnóstica concreta. */
    Optional<EntradaListaEspera> buscarActivaPorSolicitud(String idSolicitud);

    /** Devuelve todas las entradas activas ordenadas por prioridad y orden de llegada. */
    List<EntradaListaEspera> buscarActivas();

    /** Devuelve todas las entradas registradas (activas y retiradas). */
    List<EntradaListaEspera> obtenerTodas();
}

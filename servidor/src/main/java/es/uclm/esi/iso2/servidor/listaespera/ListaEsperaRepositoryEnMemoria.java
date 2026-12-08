package es.uclm.esi.iso2.servidor.listaespera;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Implementación en memoria hilo-segura de {@link IListaEsperaRepository}.
 */
public class ListaEsperaRepositoryEnMemoria implements IListaEsperaRepository {

    private static final Comparator<EntradaListaEspera> ORDEN_COLA = Comparator
            .comparingInt((EntradaListaEspera e) -> pesoPrioridad(e.prioridad()))
            .thenComparing(EntradaListaEspera::fechaInclusion)
            .thenComparing(EntradaListaEspera::idEntrada);

    private final Map<String, EntradaListaEspera> entradas = new ConcurrentHashMap<>();

    @Override
    public void guardar(EntradaListaEspera entrada) {
        Objects.requireNonNull(entrada, "La entrada de lista de espera no puede ser nula");
        entradas.put(entrada.idEntrada(), entrada);
    }

    @Override
    public Optional<EntradaListaEspera> buscarPorId(String idEntrada) {
        if (idEntrada == null || idEntrada.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(entradas.get(idEntrada.strip()));
    }

    @Override
    public Optional<EntradaListaEspera> buscarActivaPorSolicitud(String idSolicitud) {
        if (idSolicitud == null || idSolicitud.isBlank()) {
            return Optional.empty();
        }
        String solicitudLimpia = idSolicitud.strip();
        return entradas.values().stream()
                .filter(EntradaListaEspera::estaActiva)
                .filter(e -> e.idSolicitud().equalsIgnoreCase(solicitudLimpia))
                .findFirst();
    }

    @Override
    public List<EntradaListaEspera> buscarActivas() {
        return entradas.values().stream()
                .filter(EntradaListaEspera::estaActiva)
                .sorted(ORDEN_COLA)
                .toList();
    }

    @Override
    public List<EntradaListaEspera> obtenerTodas() {
        return List.copyOf(entradas.values());
    }

    private static int pesoPrioridad(Prioridad prioridad) {
        return switch (prioridad) {
            case URGENTE -> 0;
            case PREFERENTE -> 1;
            case ORDINARIA -> 2;
        };
    }
}

package es.uclm.esi.iso2.servidor.administracion.listaespera;

import java.util.List;
import java.util.Objects;

/**
 * Resultado inmutable de la consulta de la lista de espera ordenada y filtrada (CU28).
 */
public record ResultadoListaEspera(List<ResultadoEntradaListaEspera> entradas) {

    public ResultadoListaEspera {
        Objects.requireNonNull(entradas, "La lista de entradas es obligatoria");
        entradas = List.copyOf(entradas);
    }
}

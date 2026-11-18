package es.uclm.esi.iso2.servidor.medico.agendas;

import java.util.List;

/**
 * Resultado del CU17 que se envía al cliente: las agendas disponibles que cumplen los filtros, cada
 * una con el estado de sus huecos tal y como lo calcula el CU16. No incluye datos de pacientes (D-05).
 *
 * @param agendas agendas ordenadas por fecha y hora de inicio; vacía si no hay ninguna
 */
public record ResultadoConsultaAgendas(List<ResultadoAgenda> agendas) {

    public ResultadoConsultaAgendas {
        agendas = List.copyOf(agendas);
    }

    public boolean estaVacio() {
        return agendas.isEmpty();
    }

    /** Huecos en los que todavía se puede citar, sumando todas las agendas. */
    public long totalHuecosLibres() {
        return agendas.stream().mapToLong(ResultadoAgenda::huecosLibres).sum();
    }
}

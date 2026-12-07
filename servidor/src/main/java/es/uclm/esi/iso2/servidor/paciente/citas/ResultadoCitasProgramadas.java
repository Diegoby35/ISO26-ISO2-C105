package es.uclm.esi.iso2.servidor.paciente.citas;

import java.util.List;
import java.util.Objects;

/**
 * Citas del paciente en el CU01, separadas para que distinga fácilmente las futuras de las realizadas (CA3).
 * Las listas no se pueden modificar.
 *
 * @param idPaciente paciente
 * @param proximas   programadas o reprogramadas que todavía no han llegado, de la más próxima a la más lejana
 * @param realizadas realizadas, de la más reciente a la más antigua
 * @param otras      canceladas o pasadas sin realizar, de la más reciente a la más antigua
 */
public record ResultadoCitasProgramadas(
        String idPaciente,
        List<ResultadoCita> proximas,
        List<ResultadoCita> realizadas,
        List<ResultadoCita> otras) {

    public ResultadoCitasProgramadas {
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        proximas = List.copyOf(proximas);
        realizadas = List.copyOf(realizadas);
        otras = List.copyOf(otras);
    }

    /** Número total de citas mostradas. */
    public int total() {
        return proximas.size() + realizadas.size() + otras.size();
    }
}

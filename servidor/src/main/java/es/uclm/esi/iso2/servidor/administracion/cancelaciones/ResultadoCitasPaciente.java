package es.uclm.esi.iso2.servidor.administracion.cancelaciones;

import java.util.List;

/**
 * Citas de un paciente para la pantalla de cancelación (CU26): las que aún se pueden cancelar, de la más
 * próxima a la más lejana, y el historial de cancelaciones, de la más reciente a la más antigua.
 */
public record ResultadoCitasPaciente(
        String idPaciente,
        List<ResultadoCitaCancelable> cancelables,
        List<ResultadoCancelacion> cancelaciones) {

    public ResultadoCitasPaciente {
        cancelables = List.copyOf(cancelables);
        cancelaciones = List.copyOf(cancelaciones);
    }
}

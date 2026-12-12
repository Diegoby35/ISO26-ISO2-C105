package es.uclm.esi.iso2.servidor.paciente.confirmaciones;

import java.util.List;
import java.util.Objects;

/**
 * Resultado de confirmar una o varias citas (CU02): las citas que se acaban de confirmar, la agenda ya
 * actualizada y el aviso para el paciente.
 *
 * @param confirmadas citas confirmadas en esta petición, de la más próxima a la más lejana
 * @param agenda      agenda del paciente después de confirmar
 * @param aviso       mensaje para el paciente
 */
public record ResultadoConfirmacion(
        List<CitaConfirmable> confirmadas,
        ResultadoAgendaConfirmaciones agenda,
        String aviso) {

    public ResultadoConfirmacion {
        confirmadas = List.copyOf(confirmadas);
        Objects.requireNonNull(agenda, "La agenda es obligatoria");
        Objects.requireNonNull(aviso, "El aviso es obligatorio");
    }
}

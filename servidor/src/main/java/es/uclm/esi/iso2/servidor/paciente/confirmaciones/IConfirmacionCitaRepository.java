package es.uclm.esi.iso2.servidor.paciente.confirmaciones;

import java.util.List;
import java.util.Optional;

/**
 * Registro de las confirmaciones de citas del CU02 (D-45). Lo comparten el CU02, que las guarda, y el CU01, que
 * muestra al paciente qué citas tiene confirmadas.
 */
public interface IConfirmacionCitaRepository {

    /**
     * Guarda la confirmación de una cita. Si la cita ya tenía una (por ejemplo, de antes de reprogramarla), la
     * sustituye: solo cuenta la última.
     */
    ConfirmacionCita guardar(ConfirmacionCita confirmacion);

    /** Última confirmación de una cita, si la tiene (vigente o no: eso lo decide {@link ConfirmacionCita#vigentePara}). */
    Optional<ConfirmacionCita> buscarPorCita(String idCita);

    /** Confirmaciones de un paciente, de la más reciente a la más antigua. */
    List<ConfirmacionCita> buscarPorPaciente(String idPaciente);
}

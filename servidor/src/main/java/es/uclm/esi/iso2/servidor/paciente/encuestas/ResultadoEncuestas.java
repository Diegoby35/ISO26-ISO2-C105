package es.uclm.esi.iso2.servidor.paciente.encuestas;

import java.util.List;
import java.util.Objects;

/**
 * Pruebas realizadas del paciente con su encuesta (CU09), de la más reciente a la más antigua.
 *
 * @param idPaciente paciente
 * @param pruebas    pruebas realizadas, respondidas o no
 */
public record ResultadoEncuestas(String idPaciente, List<PruebaEncuesta> pruebas) {

    public ResultadoEncuestas {
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        pruebas = List.copyOf(pruebas);
    }

    /** @return las pruebas cuya encuesta todavía puede responder */
    public List<PruebaEncuesta> porResponder() {
        return pruebas.stream().filter(prueba -> !prueba.respondida()).toList();
    }

    /** @return las pruebas cuya encuesta ya ha respondido */
    public List<PruebaEncuesta> respondidas() {
        return pruebas.stream().filter(PruebaEncuesta::respondida).toList();
    }
}

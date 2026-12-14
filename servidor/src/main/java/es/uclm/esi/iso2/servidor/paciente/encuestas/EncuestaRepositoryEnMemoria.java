package es.uclm.esi.iso2.servidor.paciente.encuestas;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registro de respuestas en memoria, de solo añadir y una por prueba. Seguro ante peticiones web concurrentes.
 */
public class EncuestaRepositoryEnMemoria implements IEncuestaRepository {

    private final List<EncuestaSatisfaccion> encuestas = new CopyOnWriteArrayList<>();

    @Override
    public synchronized EncuestaSatisfaccion anadir(EncuestaSatisfaccion encuesta) {
        Objects.requireNonNull(encuesta, "La respuesta es obligatoria");
        if (buscarPorPrueba(encuesta.idPrueba()).isPresent()) {
            throw new IllegalStateException("La prueba " + encuesta.idPrueba() + " ya tiene una respuesta");
        }
        encuestas.add(encuesta);
        return encuesta;
    }

    @Override
    public Optional<EncuestaSatisfaccion> buscarPorPrueba(String idPrueba) {
        if (idPrueba == null || idPrueba.isBlank()) {
            return Optional.empty();
        }
        String buscada = idPrueba.strip();
        return encuestas.stream().filter(e -> e.idPrueba().equals(buscada)).findFirst();
    }

    @Override
    public List<EncuestaSatisfaccion> buscarPorPaciente(String idPaciente) {
        if (idPaciente == null || idPaciente.isBlank()) {
            return List.of();
        }
        String buscado = idPaciente.strip();
        return encuestas.stream()
                .filter(e -> e.idPaciente().equals(buscado))
                .sorted(Comparator.comparing(EncuestaSatisfaccion::respondidaEn).reversed()
                        .thenComparing(EncuestaSatisfaccion::idPrueba))
                .toList();
    }

    @Override
    public List<EncuestaSatisfaccion> obtenerTodas() {
        return List.copyOf(encuestas);
    }
}

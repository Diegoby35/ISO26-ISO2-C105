package es.uclm.esi.iso2.servidor.cancelacion;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registro de cancelaciones en memoria, de solo añadir (D-32). Seguro ante peticiones web concurrentes.
 */
public class CancelacionRepositoryEnMemoria implements ICancelacionRepository {

    private final List<CancelacionCita> cancelaciones = new CopyOnWriteArrayList<>();

    @Override
    public synchronized CancelacionCita anadir(CancelacionCita cancelacion) {
        Objects.requireNonNull(cancelacion, "La cancelación es obligatoria");
        if (buscarPorCita(cancelacion.idCita()).isPresent()) {
            throw new IllegalStateException("La cita " + cancelacion.idCita() + " ya tiene una cancelación registrada");
        }
        cancelaciones.add(cancelacion);
        return cancelacion;
    }

    @Override
    public Optional<CancelacionCita> buscarPorCita(String idCita) {
        if (idCita == null || idCita.isBlank()) {
            return Optional.empty();
        }
        String buscada = idCita.strip();
        return cancelaciones.stream().filter(c -> c.idCita().equals(buscada)).findFirst();
    }

    @Override
    public List<CancelacionCita> buscarPorPaciente(String idPaciente) {
        if (idPaciente == null || idPaciente.isBlank()) {
            return List.of();
        }
        String buscado = idPaciente.strip();
        return cancelaciones.stream()
                .filter(c -> c.idPaciente().equals(buscado))
                .sorted(Comparator.comparing(CancelacionCita::fechaHoraCancelacion).reversed())
                .toList();
    }

    @Override
    public List<CancelacionCita> obtenerTodas() {
        return List.copyOf(cancelaciones);
    }
}

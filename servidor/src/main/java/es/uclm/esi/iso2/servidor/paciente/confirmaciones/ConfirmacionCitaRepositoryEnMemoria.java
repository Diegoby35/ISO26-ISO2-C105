package es.uclm.esi.iso2.servidor.paciente.confirmaciones;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registro de confirmaciones en memoria, una por cita (la última). Seguro ante peticiones web concurrentes.
 */
public class ConfirmacionCitaRepositoryEnMemoria implements IConfirmacionCitaRepository {

    private final Map<String, ConfirmacionCita> porCita = new ConcurrentHashMap<>();

    @Override
    public ConfirmacionCita guardar(ConfirmacionCita confirmacion) {
        Objects.requireNonNull(confirmacion, "La confirmación es obligatoria");
        porCita.put(confirmacion.idCita(), confirmacion);
        return confirmacion;
    }

    @Override
    public Optional<ConfirmacionCita> buscarPorCita(String idCita) {
        if (idCita == null || idCita.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(porCita.get(idCita.strip()));
    }

    @Override
    public List<ConfirmacionCita> buscarPorPaciente(String idPaciente) {
        if (idPaciente == null || idPaciente.isBlank()) {
            return List.of();
        }
        String buscado = idPaciente.strip();
        return porCita.values().stream()
                .filter(c -> c.idPaciente().equals(buscado))
                .sorted(Comparator.comparing(ConfirmacionCita::confirmadaEn).reversed()
                        .thenComparing(ConfirmacionCita::idCita))
                .toList();
    }
}

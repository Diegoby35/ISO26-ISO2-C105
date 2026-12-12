package es.uclm.esi.iso2.servidor.incidencia;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registro de incidencias de los pacientes en memoria (CU08, D-53). Seguro ante peticiones web concurrentes: dar de
 * alta y actualizar están sincronizados y la reserva del identificador de envío es atómica.
 */
public class IncidenciaPacienteRepositoryEnMemoria implements IIncidenciaPacienteRepository {

    private final Map<String, IncidenciaPaciente> incidencias = new ConcurrentHashMap<>();
    private final Set<String> clavesUsadas = ConcurrentHashMap.newKeySet();

    @Override
    public synchronized IncidenciaPaciente anadir(IncidenciaPaciente incidencia) {
        Objects.requireNonNull(incidencia, "La incidencia es obligatoria");
        if (incidencias.containsKey(incidencia.id())) {
            throw new IllegalStateException("Ya existe la incidencia " + incidencia.id());
        }
        incidencias.put(incidencia.id(), incidencia);
        return incidencia;
    }

    @Override
    public synchronized IncidenciaPaciente actualizar(IncidenciaPaciente incidencia) {
        Objects.requireNonNull(incidencia, "La incidencia es obligatoria");
        if (!incidencias.containsKey(incidencia.id())) {
            throw new IllegalArgumentException("No existe la incidencia " + incidencia.id());
        }
        incidencias.put(incidencia.id(), incidencia);
        return incidencia;
    }

    @Override
    public Optional<IncidenciaPaciente> buscarPorId(String idIncidencia) {
        return idIncidencia == null ? Optional.empty() : Optional.ofNullable(incidencias.get(idIncidencia.strip()));
    }

    @Override
    public List<IncidenciaPaciente> buscarPorPaciente(String idPaciente) {
        if (idPaciente == null || idPaciente.isBlank()) {
            return List.of();
        }
        String buscado = idPaciente.strip();
        return incidencias.values().stream()
                .filter(i -> i.idPaciente().equals(buscado))
                .sorted(Comparator.comparing(IncidenciaPaciente::comunicadaEn).reversed()
                        .thenComparing(IncidenciaPaciente::id))
                .toList();
    }

    @Override
    public List<IncidenciaPaciente> buscarAbiertas() {
        return incidencias.values().stream()
                .filter(i -> i.estado() == EstadoIncidencia.ABIERTA)
                .sorted(Comparator.comparing(IncidenciaPaciente::comunicadaEn).thenComparing(IncidenciaPaciente::id))
                .toList();
    }

    @Override
    public List<IncidenciaPaciente> buscarCerradas() {
        return incidencias.values().stream()
                .filter(i -> i.estado() == EstadoIncidencia.CERRADA)
                .sorted(Comparator.comparing(IncidenciaPaciente::cerradaEn).reversed()
                        .thenComparing(IncidenciaPaciente::id))
                .toList();
    }

    @Override
    public boolean reservarClaveEnvio(String claveEnvio) {
        return claveEnvio != null && !claveEnvio.isBlank() && clavesUsadas.add(claveEnvio.strip());
    }

    @Override
    public void liberarClaveEnvio(String claveEnvio) {
        if (claveEnvio != null) {
            clavesUsadas.remove(claveEnvio.strip());
        }
    }
}

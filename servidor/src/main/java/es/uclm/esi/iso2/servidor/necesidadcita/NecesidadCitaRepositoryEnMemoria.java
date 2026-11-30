package es.uclm.esi.iso2.servidor.necesidadcita;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Repositorio de necesidades de cita en memoria, hilo-seguro. Es la implementación definitiva (D-10). */
public class NecesidadCitaRepositoryEnMemoria implements INecesidadCitaRepository {

    private final Map<String, NecesidadCita> necesidades = new ConcurrentHashMap<>();

    @Override
    public boolean guardarSiNueva(NecesidadCita necesidad) {
        return necesidades.putIfAbsent(necesidad.idNecesidad(), necesidad) == null;
    }

    @Override
    public void actualizar(NecesidadCita necesidad) {
        necesidades.put(necesidad.idNecesidad(), necesidad);
    }

    @Override
    public Optional<NecesidadCita> buscarPorId(String idNecesidad) {
        return Optional.ofNullable(idNecesidad).map(necesidades::get);
    }

    @Override
    public List<NecesidadCita> buscarPendientes() {
        return necesidades.values().stream()
                .filter(n -> n.estado() == EstadoNecesidadCita.PENDIENTE)
                .sorted(Comparator.comparing(NecesidadCita::fechaPrevista)
                        .thenComparing(NecesidadCita::idNecesidad))
                .toList();
    }

    @Override
    public List<NecesidadCita> buscarPorPrescripcion(String idPrescripcion) {
        return necesidades.values().stream()
                .filter(n -> n.idPrescripcion().equals(idPrescripcion))
                .sorted(Comparator.comparingInt(NecesidadCita::numeroRevision))
                .toList();
    }
}

package es.uclm.esi.iso2.servidor.seguimiento;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Repositorio de prescripciones de seguimiento en memoria, hilo-seguro. Como en el resto del proyecto, es
 * la implementación definitiva (D-10).
 */
public class PrescripcionSeguimientoRepositoryEnMemoria implements IPrescripcionSeguimientoRepository {

    private final Map<String, PrescripcionSeguimiento> prescripciones = new ConcurrentHashMap<>();

    @Override
    public void guardar(PrescripcionSeguimiento prescripcion) {
        prescripciones.put(prescripcion.idPrescripcion(), prescripcion);
    }

    @Override
    public Optional<PrescripcionSeguimiento> buscarPorId(String idPrescripcion) {
        return Optional.ofNullable(idPrescripcion).map(prescripciones::get);
    }

    @Override
    public List<PrescripcionSeguimiento> buscarPorPaciente(String idPaciente) {
        return filtrar(p -> p.idPaciente().equals(idPaciente));
    }

    @Override
    public List<PrescripcionSeguimiento> buscarActivas() {
        return filtrar(p -> p.estado() == EstadoPrescripcion.ACTIVA);
    }

    private List<PrescripcionSeguimiento> filtrar(Predicate<PrescripcionSeguimiento> criterio) {
        return prescripciones.values().stream().filter(criterio).toList();
    }
}

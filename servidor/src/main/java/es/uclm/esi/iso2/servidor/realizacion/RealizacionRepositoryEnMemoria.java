package es.uclm.esi.iso2.servidor.realizacion;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Realizaciones guardadas en memoria, como el resto de repositorios del servidor (D-10). */
public class RealizacionRepositoryEnMemoria implements IRealizacionRepository {

    private final Map<String, RegistroRealizacion> realizaciones = new ConcurrentHashMap<>();

    @Override
    public void guardar(RegistroRealizacion realizacion) {
        Objects.requireNonNull(realizacion, "La realización a guardar no puede ser nula");
        realizaciones.put(realizacion.idCita(), realizacion);
    }

    @Override
    public Optional<RegistroRealizacion> buscarPorCita(String idCita) {
        return Optional.ofNullable(idCita).map(realizaciones::get);
    }
}

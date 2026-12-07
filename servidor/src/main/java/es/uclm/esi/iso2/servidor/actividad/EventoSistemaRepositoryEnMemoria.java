package es.uclm.esi.iso2.servidor.actividad;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registro de eventos del sistema en memoria y solo de añadir (append-only), seguro entre hilos, igual
 * que el registro de accesos clínicos del CU35 (D-22). En producción iría a un almacén de logs protegido.
 */
public class EventoSistemaRepositoryEnMemoria implements IEventoSistemaRepository {

    private final List<EventoSistema> eventos = new CopyOnWriteArrayList<>();

    @Override
    public void anadir(EventoSistema evento) {
        eventos.add(Objects.requireNonNull(evento, "El evento a añadir no puede ser nulo"));
    }

    @Override
    public List<EventoSistema> obtenerTodos() {
        return List.copyOf(eventos);
    }
}

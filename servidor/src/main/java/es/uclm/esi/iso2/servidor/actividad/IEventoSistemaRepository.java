package es.uclm.esi.iso2.servidor.actividad;

import java.util.List;

/**
 * Almacén de eventos del sistema (CU34, D-36). Solo permite <strong>añadir</strong> y consultar: a
 * propósito no tiene métodos para modificar ni borrar eventos, para que los registros de auditoría sean
 * inmutables.
 */
public interface IEventoSistemaRepository {

    /** Añade un evento al final del registro. */
    void anadir(EventoSistema evento);

    /** Todos los eventos, en el orden en que se registraron. Lista no modificable. */
    List<EventoSistema> obtenerTodos();
}

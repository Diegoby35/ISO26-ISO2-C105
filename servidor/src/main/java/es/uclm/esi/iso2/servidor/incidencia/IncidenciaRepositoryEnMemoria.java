package es.uclm.esi.iso2.servidor.incidencia;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registro de incidencias en memoria, de solo añadir (D-12, D-35). Seguro ante peticiones web concurrentes: el
 * identificador y el alta se hacen juntos, así que dos incidencias nunca comparten identificador.
 */
public class IncidenciaRepositoryEnMemoria implements IIncidenciaRepository {

    private final List<IncidenciaPrueba> incidencias = new CopyOnWriteArrayList<>();
    /** Identificadores de envío ya usados; el conjunto concurrente hace atómica la reserva (D-35). */
    private final Set<String> clavesUsadas = ConcurrentHashMap.newKeySet();
    private long siguiente = 1;

    @Override
    public synchronized IncidenciaPrueba anadir(String idCita, String idMedico, LocalDateTime fechaRegistro,
                                                TipoIncidencia tipo, GravedadIncidencia gravedad, String descripcion) {
        IncidenciaPrueba incidencia = new IncidenciaPrueba("INC-" + siguiente, idCita, idMedico, fechaRegistro,
                tipo, gravedad, descripcion);
        incidencias.add(incidencia);
        siguiente++;
        return incidencia;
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

    @Override
    public List<IncidenciaPrueba> buscarPorCita(String idCita) {
        if (idCita == null) {
            return List.of();
        }
        return incidencias.stream().filter(i -> i.idCita().equals(idCita)).toList();
    }
}

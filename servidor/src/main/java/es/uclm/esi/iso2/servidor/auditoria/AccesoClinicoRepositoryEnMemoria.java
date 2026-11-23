package es.uclm.esi.iso2.servidor.auditoria;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registro de accesos clínicos en memoria y solo de añadir (append-only), seguro entre hilos. Como en el
 * resto del proyecto (D-10, D-12), no se exige persistencia, así que esta es la implementación que usa el
 * sistema; en producción iría a un almacén de logs protegido.
 */
public class AccesoClinicoRepositoryEnMemoria implements IAccesoClinicoRepository {

    private final List<AccesoClinico> trazas = new CopyOnWriteArrayList<>();

    @Override
    public void anadir(AccesoClinico acceso) {
        trazas.add(Objects.requireNonNull(acceso, "La traza a añadir no puede ser nula"));
    }

    @Override
    public List<AccesoClinico> buscarPorPaciente(String idPaciente) {
        if (idPaciente == null || idPaciente.isBlank()) {
            return List.of();
        }
        String buscado = idPaciente.strip();
        return trazas.stream().filter(t -> buscado.equalsIgnoreCase(t.idPaciente())).toList();
    }

    @Override
    public List<AccesoClinico> obtenerTodas() {
        return List.copyOf(trazas);
    }
}

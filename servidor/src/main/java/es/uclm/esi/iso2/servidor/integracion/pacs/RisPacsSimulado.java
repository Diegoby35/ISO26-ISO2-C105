package es.uclm.esi.iso2.servidor.integracion.pacs;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * RIS/PACS simulado en memoria (D-04, D-13, D-40): guarda los estudios que se le registran y permite simular que
 * el sistema no está disponible, para probar el aviso del CU19. Lo sustituirá el adaptador real del CU36.
 */
public class RisPacsSimulado implements IRisPacs {

    static final String MENSAJE_NO_DISPONIBLE = "No se puede conectar con el RIS/PACS";

    private final Map<String, EstudioImagen> estudiosPorCita = new ConcurrentHashMap<>();
    private volatile boolean disponible = true;

    /** Registra (o sustituye) el estudio de una prueba, como si la modalidad lo hubiera enviado al PACS. */
    public void registrarEstudio(EstudioImagen estudio) {
        Objects.requireNonNull(estudio, "El estudio no puede ser nulo");
        estudiosPorCita.put(estudio.idCita(), estudio);
    }

    /** Simula que el RIS/PACS deja de responder (false) o vuelve a estar disponible (true). */
    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    @Override
    public Optional<EstudioImagen> buscarEstudioDePrueba(String idCita) {
        if (!disponible) {
            throw new PacsNoDisponibleException(MENSAJE_NO_DISPONIBLE);
        }
        return Optional.ofNullable(idCita).map(String::strip).map(estudiosPorCita::get);
    }
}

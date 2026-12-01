package es.uclm.esi.iso2.servidor.necesidadcita;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a las necesidades de cita de seguimiento (CU13, D-34). Es un modelo compartido: lo rellena el CU13 y
 * lo leerán admisión (CU25) y la lista de espera para asignarlas (D-15).
 */
public interface INecesidadCitaRepository {

    /**
     * Guarda la necesidad solo si no hay ya otra con el mismo identificador, en una sola operación atómica.
     *
     * @return true si se guardó; false si ya existía (la revisión ya estaba generada)
     */
    boolean guardarSiNueva(NecesidadCita necesidad);

    /** Sustituye una necesidad existente (por ejemplo, al asignarla). */
    void actualizar(NecesidadCita necesidad);

    Optional<NecesidadCita> buscarPorId(String idNecesidad);

    /** Necesidades pendientes de asignación, de la fecha prevista más antigua a la más reciente. */
    List<NecesidadCita> buscarPendientes();

    /** Necesidades de una prescripción, en cualquier estado y por número de revisión. */
    List<NecesidadCita> buscarPorPrescripcion(String idPrescripcion);
}

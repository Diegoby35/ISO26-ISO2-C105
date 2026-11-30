package es.uclm.esi.iso2.servidor.cancelacion;

import java.util.List;
import java.util.Optional;

/**
 * Registro de las cancelaciones de citas (D-30). Solo se añaden: una cancelación no se modifica ni se borra.
 */
public interface ICancelacionRepository {

    /** Guarda una cancelación nueva. */
    CancelacionCita anadir(CancelacionCita cancelacion);

    /** Cancelación de una cita, si la tiene. */
    Optional<CancelacionCita> buscarPorCita(String idCita);

    /** Cancelaciones de un paciente, de la más reciente a la más antigua. */
    List<CancelacionCita> buscarPorPaciente(String idPaciente);

    /** Todas las cancelaciones, en orden de registro. */
    List<CancelacionCita> obtenerTodas();
}

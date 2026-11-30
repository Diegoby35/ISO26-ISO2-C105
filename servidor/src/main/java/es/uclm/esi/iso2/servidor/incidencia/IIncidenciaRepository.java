package es.uclm.esi.iso2.servidor.incidencia;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Registro de las incidencias de las pruebas (CU21, D-35). Es de solo añadir (D-12): no hay operaciones para
 * modificar ni borrar. Lo escribe el CU21 y lo leerán admisión (RF21) y los informes operativos (CU31).
 */
public interface IIncidenciaRepository {

    /**
     * Añade una incidencia nueva y le asigna su identificador.
     *
     * @return la incidencia guardada, con su identificador
     */
    IncidenciaPrueba anadir(String idCita, String idMedico, LocalDateTime fechaRegistro, TipoIncidencia tipo,
                            GravedadIncidencia gravedad, String descripcion);

    /** Incidencias de una cita, en el orden en que se registraron; vacía si no hay o la cita es null. */
    List<IncidenciaPrueba> buscarPorCita(String idCita);
}

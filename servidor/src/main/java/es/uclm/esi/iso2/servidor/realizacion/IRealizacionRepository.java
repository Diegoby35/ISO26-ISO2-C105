package es.uclm.esi.iso2.servidor.realizacion;

import java.util.Optional;

/** Acceso a las realizaciones registradas. Lo escribe el CU20 y lo leerá el CU18 (D-20). */
public interface IRealizacionRepository {

    /** Guarda la realización de una cita; si ya había una de la misma cita, la sustituye. */
    void guardar(RegistroRealizacion realizacion);

    Optional<RegistroRealizacion> buscarPorCita(String idCita);
}

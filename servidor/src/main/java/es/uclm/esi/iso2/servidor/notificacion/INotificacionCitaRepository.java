package es.uclm.esi.iso2.servidor.notificacion;

import java.util.List;
import java.util.Optional;

/** Repositorio compartido de notificaciones y recordatorios de citas (CU05). */
public interface INotificacionCitaRepository {

    void guardar(NotificacionCita notificacion);

    boolean guardarSiNueva(NotificacionCita notificacion);

    Optional<NotificacionCita> buscarPorId(String idNotificacion);

    List<NotificacionCita> buscarPorPaciente(String idPaciente);

    List<NotificacionCita> buscarPorCita(String idCita);

    List<NotificacionCita> buscarProgramadas();

    List<NotificacionCita> obtenerTodas();
}
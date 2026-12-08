package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;

import java.util.List;

/**
 * Contrato del CU05 - Recepción de notificaciones y recordatorios de citas (Módulo Paciente, D-43).
 *
 * <p>Programar y remitir los recordatorios lo hace el sistema (el temporizador llama a
 * {@link #procesarRecordatoriosPendientes(int, CanalNotificacion)}); el paciente solo consulta su buzón, las
 * instrucciones de preparación de sus citas y marca sus recordatorios como leídos.</p>
 */
public interface INotificacionRecordatoriosService {

    ResultadoNotificacionCita programarRecordatorioSegunAntelacion(
            String idCita, int antelacionHoras, CanalNotificacion canal);

    ResultadoInstruccionesPreparacion obtenerInstruccionesAsociadas(String idCita);

    ResultadoNotificacionCita remitirNotificacionAlCanal(String idNotificacion);

    ResultadoProgramacionRecordatorios procesarRecordatoriosPendientes(
            int antelacionHorasPorDefecto, CanalNotificacion canalPorDefecto);

    /**
     * Buzón del paciente: los recordatorios ya enviados (nuevos y leídos). Solo lee, no cambia su estado.
     *
     * @throws SecurityException si el solicitante no es el propio paciente
     */
    List<ResultadoNotificacionCita> recibirRecordatorios(String idSolicitante, String idPaciente);

    /**
     * Marca como leído un recordatorio enviado al propio solicitante. Si ya estaba leído, no cambia nada.
     *
     * @throws IllegalArgumentException con el mismo mensaje si el recordatorio no existe, es de otro paciente o
     *                                  todavía no se ha enviado
     */
    ResultadoNotificacionCita marcarComoLeida(String idSolicitante, String idNotificacion);

    /**
     * Instrucciones de preparación de una cita del propio paciente.
     *
     * @throws SecurityException        si el solicitante no es el propio paciente
     * @throws IllegalArgumentException con el mismo mensaje si la cita no existe o es de otro paciente
     */
    ResultadoInstruccionesPreparacion consultarInstruccionesPreparacion(
            String idSolicitante, String idPaciente, String idCita);
}

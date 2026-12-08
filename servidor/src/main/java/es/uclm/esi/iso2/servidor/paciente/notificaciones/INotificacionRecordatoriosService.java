package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;

import java.util.List;

/**
 * Contrato del CU05 - Recepción de notificaciones y recordatorios de citas (Módulo Paciente).
 */
public interface INotificacionRecordatoriosService {

    ResultadoNotificacionCita programarRecordatorioSegunAntelacion(
            String idCita, int antelacionHoras, CanalNotificacion canal);

    ResultadoInstruccionesPreparacion obtenerInstruccionesAsociadas(String idCita);

    ResultadoNotificacionCita remitirNotificacionAlCanal(String idNotificacion);

    ResultadoProgramacionRecordatorios procesarRecordatoriosPendientes(
            int antelacionHorasPorDefecto, CanalNotificacion canalPorDefecto);

    List<ResultadoNotificacionCita> recibirRecordatorios(String idSolicitante, String idPaciente);

    ResultadoInstruccionesPreparacion consultarInstruccionesPreparacion(
            String idSolicitante, String idPaciente, String idCita);
}
package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import java.util.List;

/** Resultado del procesamiento periódico o manual de recordatorios pendientes en el servidor. */
public record ResultadoProgramacionRecordatorios(
        int recordatoriosProgramados,
        int notificacionesRemitidas,
        int citasOmitidas,
        List<ResultadoNotificacionCita> notificacionesProcesadas) {
}
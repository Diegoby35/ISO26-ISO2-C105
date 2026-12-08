package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoInstruccionesPreparacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoNotificacionCita;

import java.util.List;

/** Estado renderizado en la vista web del paciente para recordatorios e instrucciones (CU05). */
public record RespuestaNotificaciones(
        String idPaciente,
        String idCitaSeleccionada,
        List<ResultadoNotificacionCita> recordatorios,
        ResultadoInstruccionesPreparacion instrucciones,
        String mensajeExito,
        String mensajeError) {
}
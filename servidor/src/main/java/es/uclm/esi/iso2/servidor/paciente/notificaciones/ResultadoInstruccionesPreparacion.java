package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import java.time.LocalDateTime;

/** Detalle de las instrucciones de preparación previa asociadas a una cita. */
public record ResultadoInstruccionesPreparacion(
        String idCita,
        String idPaciente,
        String nombrePruebaOConsulta,
        LocalDateTime fechaHoraCita,
        String preparacionPrevia,
        boolean requiereContraste,
        boolean requiereConsentimiento,
        String requisitosSeguridad,
        String resumenFormateado) {
}
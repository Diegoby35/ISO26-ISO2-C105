package es.uclm.esi.iso2.servidor.administracion.agendas;

import java.time.LocalDate;
import java.time.LocalTime;

import es.uclm.esi.iso2.servidor.agenda.medico.EventoAgendaMedico;
import es.uclm.esi.iso2.servidor.agenda.medico.TipoEvento;

/**
 * DTO de salida inmutable con la información de un evento de la agenda de un médico (CU27).
 */
public record ResultadoEventoAgenda(
        String id,
        String idDoctor,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        TipoEvento tipo,
        String descripcion
) {
    public static ResultadoEventoAgenda desde(EventoAgendaMedico evento) {
        return new ResultadoEventoAgenda(
                evento.getId(),
                evento.getIdDoctor(),
                evento.getFecha(),
                evento.getHoraInicio(),
                evento.getHoraFin(),
                evento.getTipo(),
                evento.getDescripcion()
        );
    }
}

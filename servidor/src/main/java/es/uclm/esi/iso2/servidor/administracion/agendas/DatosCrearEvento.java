package es.uclm.esi.iso2.servidor.administracion.agendas;

import java.time.LocalDate;
import java.time.LocalTime;

import es.uclm.esi.iso2.servidor.agenda.medico.TipoEvento;

/**
 * Datos de entrada para programar un evento en la agenda diaria de un médico (CU27).
 */
public record DatosCrearEvento(
        String idDoctor,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        TipoEvento tipo,
        String descripcion
) {}

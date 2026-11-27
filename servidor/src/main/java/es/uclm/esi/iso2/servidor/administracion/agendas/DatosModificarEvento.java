package es.uclm.esi.iso2.servidor.administracion.agendas;

import java.time.LocalTime;

import es.uclm.esi.iso2.servidor.agenda.medico.TipoEvento;

/**
 * Datos de entrada para modificar un evento existente en la agenda diaria de un médico (CU27).
 */
public record DatosModificarEvento(
        String idEvento,
        LocalTime nuevaHoraInicio,
        LocalTime nuevaHoraFin,
        TipoEvento nuevoTipo,
        String nuevaDescripcion
) {}

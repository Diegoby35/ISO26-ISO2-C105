package es.uclm.esi.iso2.servidor.paciente.cambios;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Una solicitud de cambio tal y como la ve el paciente (CU03).
 *
 * @param idSolicitud   solicitud
 * @param idCita        cita que quiere cambiar
 * @param fechaHoraCita fecha y hora de la cita cuando lo pidió
 * @param motivo        motivo que escribió
 * @param preferencias  nuevas opciones preferidas, en orden
 * @param registradaEn  momento de la solicitud
 * @param estado        estado de la solicitud
 * @param aviso         mensaje para el paciente al registrarla, o null al listarla
 */
public record ResultadoSolicitudCambio(
        String idSolicitud,
        String idCita,
        LocalDateTime fechaHoraCita,
        String motivo,
        List<PreferenciaCambio> preferencias,
        LocalDateTime registradaEn,
        EstadoSolicitudCambio estado,
        String aviso) {

    public ResultadoSolicitudCambio {
        Objects.requireNonNull(idSolicitud, "La solicitud es obligatoria");
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(fechaHoraCita, "La fecha de la cita es obligatoria");
        Objects.requireNonNull(motivo, "El motivo es obligatorio");
        preferencias = List.copyOf(preferencias);
        Objects.requireNonNull(registradaEn, "El momento de la solicitud es obligatorio");
        Objects.requireNonNull(estado, "El estado es obligatorio");
    }

    static ResultadoSolicitudCambio desde(SolicitudCambioCita solicitud, String aviso) {
        return new ResultadoSolicitudCambio(solicitud.id(), solicitud.idCita(), solicitud.fechaHoraCita(),
                solicitud.motivo(), solicitud.preferencias(), solicitud.registradaEn(), solicitud.estado(), aviso);
    }
}

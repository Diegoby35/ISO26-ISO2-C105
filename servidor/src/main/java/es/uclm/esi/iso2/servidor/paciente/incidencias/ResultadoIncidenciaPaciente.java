package es.uclm.esi.iso2.servidor.paciente.incidencias;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.incidencia.EstadoIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPaciente;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;

/**
 * Una incidencia tal y como la ve el paciente que la comunicó (CU08). No dice qué administrativo la cerró.
 *
 * @param idIncidencia  incidencia
 * @param idCita        cita a la que se refiere
 * @param fechaHoraCita fecha y hora de la cita, o null si la cita ya no está en el sistema
 * @param tipo          tipo de incidencia
 * @param descripcion   lo que escribió el paciente
 * @param comunicadaEn  cuándo la comunicó
 * @param estado        abierta o cerrada
 * @param respuesta     respuesta de Admisión, o null si sigue abierta
 * @param cerradaEn     cuándo se cerró, o null si sigue abierta
 * @param aviso         mensaje para el paciente al comunicarla, o null al listarla
 */
public record ResultadoIncidenciaPaciente(
        String idIncidencia,
        String idCita,
        LocalDateTime fechaHoraCita,
        TipoIncidenciaPaciente tipo,
        String descripcion,
        LocalDateTime comunicadaEn,
        EstadoIncidencia estado,
        String respuesta,
        LocalDateTime cerradaEn,
        String aviso) {

    public ResultadoIncidenciaPaciente {
        Objects.requireNonNull(idIncidencia, "La incidencia es obligatoria");
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(tipo, "El tipo es obligatorio");
        Objects.requireNonNull(descripcion, "La descripción es obligatoria");
        Objects.requireNonNull(comunicadaEn, "El momento de la comunicación es obligatorio");
        Objects.requireNonNull(estado, "El estado es obligatorio");
    }

    static ResultadoIncidenciaPaciente desde(IncidenciaPaciente incidencia, LocalDateTime fechaHoraCita, String aviso) {
        return new ResultadoIncidenciaPaciente(incidencia.id(), incidencia.idCita(), fechaHoraCita, incidencia.tipo(),
                incidencia.descripcion(), incidencia.comunicadaEn(), incidencia.estado(), incidencia.respuesta(),
                incidencia.cerradaEn(), aviso);
    }
}

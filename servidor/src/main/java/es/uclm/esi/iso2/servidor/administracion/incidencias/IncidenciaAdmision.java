package es.uclm.esi.iso2.servidor.administracion.incidencias;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.EstadoIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;

/**
 * Una incidencia tal y como la ve Admisión (CU08, D-53). A diferencia de los informes operativos del CU31, Admisión
 * sí ve la descripción, el paciente y la cita, porque es quien tiene que resolverla.
 *
 * @param idIncidencia     incidencia
 * @param idPaciente       paciente que la comunicó
 * @param idCita           cita a la que se refiere
 * @param fechaHoraCita    fecha y hora de la cita, o null si la cita ya no está en el sistema
 * @param tipoCita         consulta o prueba, o null si la cita ya no está en el sistema
 * @param tipo             tipo de incidencia
 * @param descripcion      lo que escribió el paciente
 * @param comunicadaEn     cuándo la comunicó
 * @param estado           abierta o cerrada
 * @param idAdministrativo quien la cerró, o null si sigue abierta
 * @param respuesta        respuesta de Admisión, o null si sigue abierta
 * @param cerradaEn        cuándo se cerró, o null si sigue abierta
 */
public record IncidenciaAdmision(
        String idIncidencia,
        String idPaciente,
        String idCita,
        LocalDateTime fechaHoraCita,
        TipoCita tipoCita,
        TipoIncidenciaPaciente tipo,
        String descripcion,
        LocalDateTime comunicadaEn,
        EstadoIncidencia estado,
        String idAdministrativo,
        String respuesta,
        LocalDateTime cerradaEn) {

    public IncidenciaAdmision {
        Objects.requireNonNull(idIncidencia, "La incidencia es obligatoria");
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(tipo, "El tipo es obligatorio");
        Objects.requireNonNull(descripcion, "La descripción es obligatoria");
        Objects.requireNonNull(comunicadaEn, "El momento de la comunicación es obligatorio");
        Objects.requireNonNull(estado, "El estado es obligatorio");
    }
}

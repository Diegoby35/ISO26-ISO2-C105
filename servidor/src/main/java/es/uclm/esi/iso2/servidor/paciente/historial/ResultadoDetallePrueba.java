package es.uclm.esi.iso2.servidor.paciente.historial;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Detalle de una prueba realizada del paciente y su resultado (CU07).
 *
 * <p>Si la prueba tiene un informe firmado, trae el <strong>informe vigente</strong> (la última versión
 * firmada, D-23). Los borradores no se muestran nunca: mientras no hay ninguna versión firmada, los campos del
 * informe son null e {@link #informeDisponible()} es false.</p>
 *
 * @param idCita            cita de la prueba
 * @param idPaciente        paciente de la prueba
 * @param nombrePrueba      nombre del tipo de prueba, o un texto genérico si no se conoce
 * @param modalidad         modalidad de imagen, o null si no se conoce
 * @param fechaRealizacion  fecha y hora en que se realizó
 * @param idInforme         versión vigente del informe, o null si no hay informe firmado
 * @param versionInforme    número de esa versión (mayor que 1 si el informe se ha corregido), o null
 * @param fechaFirma        fecha de la firma de esa versión, o null
 * @param hallazgos         hallazgos del informe vigente, o null
 * @param conclusion        conclusión del informe vigente, o null
 * @param recomendaciones   recomendaciones del informe vigente, o null
 */
public record ResultadoDetallePrueba(
        String idCita,
        String idPaciente,
        String nombrePrueba,
        String modalidad,
        LocalDateTime fechaRealizacion,
        String idInforme,
        Integer versionInforme,
        LocalDateTime fechaFirma,
        String hallazgos,
        String conclusion,
        String recomendaciones) {

    public ResultadoDetallePrueba {
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        Objects.requireNonNull(nombrePrueba, "El nombre de la prueba es obligatorio");
        Objects.requireNonNull(fechaRealizacion, "La fecha de realización es obligatoria");
    }

    /** @return true si la prueba ya tiene un informe firmado que el paciente puede leer */
    public boolean informeDisponible() {
        return idInforme != null;
    }
}

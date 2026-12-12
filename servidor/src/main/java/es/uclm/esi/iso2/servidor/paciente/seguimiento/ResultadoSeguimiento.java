package es.uclm.esi.iso2.servidor.paciente.seguimiento;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;

/**
 * Una prueba de seguimiento del plan del paciente (CU10, D-44), con lo que el paciente necesita saber y nada
 * más (D-05): qué prueba es, para qué (objetivo), cada cuánto (frecuencia), cómo prepararla (indicaciones) y
 * cuándo serán las próximas revisiones. No lleva el médico ni la fecha en que se registró la prescripción.
 *
 * @param idPrescripcion     prescripción de origen (CU12), como referencia
 * @param nombrePrueba       nombre del tipo de prueba del catálogo
 * @param modalidad          modalidad de imagen; null si el tipo ya no está en el catálogo
 * @param objetivo           motivo clínico del seguimiento
 * @param explicacion        explicación del médico sobre el seguimiento; vacío si no la dio
 * @param periodicidad       frecuencia: cada cuánto se repite y cuántas revisiones hay
 * @param fechaInicio        fecha prevista de la primera revisión
 * @param estado             activo o finalizado
 * @param indicaciones       indicaciones de preparación y seguridad de la prueba; vacía si no tiene
 * @param proximasRevisiones revisiones pendientes con su fecha estimada; vacía si el seguimiento terminó
 */
public record ResultadoSeguimiento(
        String idPrescripcion,
        String nombrePrueba,
        String modalidad,
        MotivoSeguimiento objetivo,
        String explicacion,
        Periodicidad periodicidad,
        LocalDate fechaInicio,
        EstadoPrescripcion estado,
        List<String> indicaciones,
        List<RevisionPrevista> proximasRevisiones) {

    public ResultadoSeguimiento {
        Objects.requireNonNull(idPrescripcion, "La prescripción es obligatoria");
        explicacion = explicacion == null ? "" : explicacion;
        indicaciones = List.copyOf(indicaciones);
        proximasRevisiones = List.copyOf(proximasRevisiones);
    }

    /** True si el seguimiento sigue en curso. */
    public boolean activo() {
        return estado == EstadoPrescripcion.ACTIVA;
    }
}

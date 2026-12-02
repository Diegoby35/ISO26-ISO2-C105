package es.uclm.esi.iso2.servidor.administracion.seguimiento;

import java.util.List;
import java.util.Objects;

/**
 * Resumen de una ejecución de la generación automática (CU13).
 *
 * @param prescripcionesEvaluadas prescripciones activas que se revisaron
 * @param prescripcionesOmitidas  las que no eran válidas (paciente o tipo de prueba que ya no existen)
 * @param nuevas                  necesidades creadas en esta ejecución; las ya generadas antes no se repiten
 */
public record ResultadoGeneracionSeguimiento(
        int prescripcionesEvaluadas,
        int prescripcionesOmitidas,
        List<ResultadoNecesidadCita> nuevas) {

    public ResultadoGeneracionSeguimiento {
        Objects.requireNonNull(nuevas, "La lista de necesidades nuevas es obligatoria");
        nuevas = List.copyOf(nuevas);
    }
}

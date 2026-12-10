package es.uclm.esi.iso2.servidor.administracion.huecos;

import java.util.List;

/**
 * Resultado de la consulta de huecos disponibles y entradas activas ordenadas por prioridad y llegada (CU30).
 * Cada hueco incluye únicamente las entradas con solicitud pendiente y sin conflicto del paciente en ese horario.
 */
public record ResultadoHuecosAgenda(
        List<HuecoDisponible> huecos,
        List<EntradaEsperandoHueco> entradasCompatibles) {

    public ResultadoHuecosAgenda {
        huecos = huecos == null ? List.of() : List.copyOf(huecos);
        entradasCompatibles = entradasCompatibles == null ? List.of() : List.copyOf(entradasCompatibles);
    }
}

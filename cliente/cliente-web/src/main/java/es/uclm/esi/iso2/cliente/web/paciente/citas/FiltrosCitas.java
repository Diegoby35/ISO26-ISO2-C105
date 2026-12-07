package es.uclm.esi.iso2.cliente.web.paciente.citas;

/**
 * Filtros del CU01 tal como los escribió el paciente, sin convertir, para volver a rellenar el formulario.
 *
 * @param desde  fecha desde, o null
 * @param hasta  fecha hasta, o null
 * @param tipo   tipo de cita, o null
 * @param estado estado de la cita, o null
 */
public record FiltrosCitas(String desde, String hasta, String tipo, String estado) {

    /** Sin filtros. */
    public static FiltrosCitas vacios() {
        return new FiltrosCitas(null, null, null, null);
    }
}

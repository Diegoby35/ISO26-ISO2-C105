package es.uclm.esi.iso2.servidor.paciente.citas;

import java.time.LocalDate;

import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Filtro de la consulta de citas del CU01. Cada campo es opcional: null significa que no se filtra por él. Las
 * fechas incluyen los días indicados. Lo valida el servidor.
 *
 * @param desde  primer día de las citas que se quieren ver, o null
 * @param hasta  último día de las citas que se quieren ver, o null
 * @param tipo   consulta o prueba diagnóstica, o null
 * @param estado estado de la cita, o null
 */
public record FiltroCitas(LocalDate desde, LocalDate hasta, TipoCita tipo, EstadoCita estado) {

    /** Sin ningún filtro: todas las citas del paciente. */
    public static FiltroCitas todas() {
        return new FiltroCitas(null, null, null, null);
    }
}

package es.uclm.esi.iso2.servidor.administracion.huecos;

import java.time.LocalTime;

/**
 * Datos de entrada para asignar manualmente una entrada de lista de espera a un hueco libre (CU30).
 */
public record DatosAsignarHueco(
        String idAgenda,
        LocalTime hora,
        String idEntrada) {
}

package es.uclm.esi.iso2.servidor.administracion.pacientes;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Ficha resultante de una operación del CU23.
 *
 * @param ficha ficha tal y como ha quedado guardada
 * @param aviso confirmación de lo que se acaba de guardar; null en una consulta
 */
public record ResultadoPaciente(FichaPaciente ficha, String aviso) {
}

package es.uclm.esi.iso2.servidor.administracion.bajas;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Lo que el CU24 muestra de un paciente en el listado y en la confirmación: solo lo necesario para
 * identificarlo (D-05), sin teléfono ni correo.
 *
 * @param idPaciente identificador interno del paciente
 * @param documento  DNI o NIE
 * @param nombre     nombre
 * @param apellidos  apellidos
 */
public record ResumenPaciente(String idPaciente, String documento, String nombre, String apellidos) {

    static ResumenPaciente de(FichaPaciente ficha) {
        return new ResumenPaciente(ficha.idPaciente(), ficha.documento().valor(), ficha.nombre(), ficha.apellidos());
    }
}

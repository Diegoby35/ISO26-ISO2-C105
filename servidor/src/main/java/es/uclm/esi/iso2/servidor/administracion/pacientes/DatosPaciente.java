package es.uclm.esi.iso2.servidor.administracion.pacientes;

import java.time.LocalDate;

/**
 * Datos de la ficha que escribe el administrativo en el alta o en la modificación (CU23). Los valida el servidor.
 *
 * @param documento       DNI o NIE
 * @param nombre          nombre
 * @param apellidos       apellidos
 * @param fechaNacimiento fecha de nacimiento
 * @param telefono        teléfono; opcional
 * @param correo          correo electrónico; opcional
 */
public record DatosPaciente(
        String documento,
        String nombre,
        String apellidos,
        LocalDate fechaNacimiento,
        String telefono,
        String correo) {
}

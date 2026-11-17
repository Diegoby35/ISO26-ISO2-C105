package es.uclm.esi.iso2.servidor.administracion.pacientes;

import java.time.LocalDate;

/** Datos editables de la ficha; el identificador interno lo genera el servidor en el alta. */
public record DatosFichaPaciente(
        String documentoIdentidad,
        String nombre,
        String apellidos,
        LocalDate fechaNacimiento,
        String telefono,
        String correo) {
}

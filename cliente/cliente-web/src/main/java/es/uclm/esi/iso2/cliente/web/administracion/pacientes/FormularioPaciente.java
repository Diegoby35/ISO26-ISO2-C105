package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

/** Valores de texto que envía el formulario web para una ficha de paciente. */
public record FormularioPaciente(
        String documentoIdentidad,
        String nombre,
        String apellidos,
        String fechaNacimiento,
        String telefono,
        String correo) {
}

package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import java.util.Map;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Datos del paciente tal y como los escribe el administrativo en el formulario del CU23 (texto sin convertir).
 * El cliente no los valida: eso lo hace el servidor (D-13).
 *
 * @param documento       DNI o NIE
 * @param nombre          nombre
 * @param apellidos       apellidos
 * @param fechaNacimiento fecha de nacimiento (AAAA-MM-DD)
 * @param telefono        teléfono
 * @param correo          correo electrónico
 */
public record FormularioPaciente(
        String documento,
        String nombre,
        String apellidos,
        String fechaNacimiento,
        String telefono,
        String correo) {

    /** Formulario con los campos de una petición; los que no vienen quedan a null. */
    public static FormularioPaciente desdeCampos(Map<String, String> campos) {
        return new FormularioPaciente(campos.get("documento"), campos.get("nombre"), campos.get("apellidos"),
                campos.get("fechaNacimiento"), campos.get("telefono"), campos.get("correo"));
    }

    /** Formulario relleno con la ficha de un paciente, para modificarla. */
    public static FormularioPaciente desdeFicha(FichaPaciente ficha) {
        return new FormularioPaciente(ficha.documento().valor(), ficha.nombre(), ficha.apellidos(),
                ficha.fechaNacimiento().toString(), ficha.telefono(), ficha.correo());
    }

    /** Formulario vacío, para un alta. */
    public static FormularioPaciente vacio() {
        return new FormularioPaciente(null, null, null, null, null, null);
    }
}

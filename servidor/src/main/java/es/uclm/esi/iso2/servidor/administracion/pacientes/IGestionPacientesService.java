package es.uclm.esi.iso2.servidor.administracion.pacientes;

/**
 * Contrato del servidor para el CU23 - Dar de alta y modificar datos de los pacientes (issues #8, #122 y #121).
 *
 * <p>Solo lo puede usar el personal administrativo. En todas las operaciones los permisos se comprueban antes
 * que los datos.
 */
public interface IGestionPacientesService {

    /**
     * Pacientes que cumplen el filtro.
     *
     * @param idAdministrativo administrativo autenticado que hace la petición
     * @param filtro           texto que se busca en el identificador, el documento o el nombre y apellidos;
     *                         null o vacío para verlos todos
     * @throws SecurityException si el usuario no es administrativo
     */
    ResultadoListadoPacientes consultarPacientes(String idAdministrativo, String filtro);

    /**
     * Ficha de un paciente.
     *
     * @throws SecurityException        si el usuario no es administrativo
     * @throws IllegalArgumentException si falta el identificador o el paciente no existe
     */
    ResultadoPaciente consultarPaciente(String idAdministrativo, String idPaciente);

    /**
     * Da de alta a un paciente. El servidor genera su identificador.
     *
     * @throws SecurityException        si el usuario no es administrativo
     * @throws IllegalArgumentException si falta un campo obligatorio o alguno no es válido
     * @throws IllegalStateException    si ya hay un paciente con ese DNI/NIE
     */
    ResultadoPaciente darDeAlta(String idAdministrativo, DatosPaciente datos);

    /**
     * Modifica la ficha de un paciente. Su identificador no cambia.
     *
     * @throws SecurityException        si el usuario no es administrativo
     * @throws IllegalArgumentException si el paciente no existe, falta un campo obligatorio o alguno no es válido
     * @throws IllegalStateException    si otro paciente tiene ya ese DNI/NIE
     */
    ResultadoPaciente modificar(String idAdministrativo, String idPaciente, DatosPaciente datos);
}

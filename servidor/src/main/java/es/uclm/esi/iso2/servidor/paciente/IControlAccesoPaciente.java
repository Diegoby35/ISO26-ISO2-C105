package es.uclm.esi.iso2.servidor.paciente;

/**
 * Contrato de autorización de los casos de uso del paciente (portal del paciente, CU01 a CU08).
 *
 * <p>Aplica la inversión de dependencias (DIP) igual que {@code IControlAccesoMedico} o
 * {@code IControlAccesoAdministrativo}: el caso de uso no sabe cómo se identifica al paciente (SSO del SESCAM),
 * solo pregunta si el usuario es un paciente. El identificador del usuario paciente es su propio
 * identificador de paciente, así que un paciente solo puede pedir sus datos (D-39).</p>
 */
public interface IControlAccesoPaciente {

    /**
     * @param idUsuario identificador del usuario que hace la petición (SSO simulado)
     * @return true si es un paciente registrado en el SESCAM
     */
    boolean esPaciente(String idUsuario);
}

package es.uclm.esi.iso2.servidor.administracion.bajas;

/**
 * Contrato del servidor para el CU24 - Baja de un paciente (issues #47, #125 y #123, D-37).
 *
 * <p>La baja es lógica: la ficha y el historial del paciente se conservan (D-12, D-21) y el paciente deja de
 * salir en los listados de pacientes activos. Solo lo puede usar el personal administrativo.
 *
 * <p>Errores comunes: {@link SecurityException} si el usuario no es administrativo (se comprueba antes que los
 * datos), {@link IllegalArgumentException} si faltan datos, no son válidos o el paciente no existe, e
 * {@link IllegalStateException} si el paciente ya estaba dado de baja.
 */
public interface IBajaPacientesService {

    /**
     * Pacientes activos (sin baja) que cumplen el filtro, para elegir a quién dar de baja.
     *
     * @param idAdministrativo administrativo autenticado que hace la petición
     * @param filtro           texto que se busca en el identificador, el documento o el nombre y apellidos;
     *                         null o vacío para verlos todos
     */
    ResultadoPacientesActivos consultarPacientesActivos(String idAdministrativo, String filtro);

    /**
     * Datos del paciente que se va a dar de baja, para que el administrativo confirme la acción.
     *
     * @throws IllegalStateException si el paciente ya está dado de baja
     */
    ResultadoBajaPaciente consultarPaciente(String idAdministrativo, String idPaciente);

    /**
     * Da de baja al paciente con el motivo indicado; la fecha la pone el servidor.
     *
     * @param idAdministrativo administrativo autenticado que hace la petición
     * @param datos            paciente y motivo de la baja
     */
    ResultadoBajaPaciente darDeBaja(String idAdministrativo, DatosBaja datos);
}

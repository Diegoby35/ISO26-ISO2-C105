package es.uclm.esi.iso2.servidor.administrador.auditoria;

/**
 * Contrato del servidor para el CU35 - Auditoría de accesos a datos clínicos (issues #46 y #147).
 *
 * <p>El administrador del sistema consulta quién ha visto, descargado, creado o modificado datos clínicos
 * de un paciente, para resolver reclamaciones de privacidad. Es solo de lectura: las trazas no se pueden
 * modificar ni borrar (D-22).
 */
public interface IAuditoriaAccesosService {

    /**
     * Accesos a los datos clínicos de un paciente, del más reciente al más antiguo.
     *
     * @param idAdministrador administrador autenticado que hace la petición
     * @param datos           paciente y, opcionalmente, rango de fechas
     * @throws SecurityException        si el usuario no es administrador del sistema
     * @throws IllegalArgumentException si falta el paciente o la fecha inicial es posterior a la final
     */
    ResultadoAuditoria consultarAccesos(String idAdministrador, DatosConsultaAuditoria datos);
}

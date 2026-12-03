package es.uclm.esi.iso2.servidor.administrador.actividad;

/**
 * Contrato del servidor para el CU34 - Auditoría de actividades del sistema (issues #21 y #144).
 *
 * <p>El administrador del sistema consulta las acciones administrativas y los eventos de sesión de todos
 * los usuarios, filtrando por usuario, fecha o tipo de evento, para detectar anomalías o errores. Es solo
 * de lectura: los registros no se pueden modificar ni borrar (D-36).
 */
public interface IAuditoriaSistemaService {

    /**
     * Eventos del sistema que cumplen los filtros, del más reciente al más antiguo. Cada consulta queda a
     * su vez registrada como {@code CONSULTA_AUDITORIA}, también si se rechaza.
     *
     * @param idAdministrador administrador autenticado que hace la petición
     * @param datos           filtros; null equivale a no filtrar
     * @throws SecurityException        si el usuario no es administrador del sistema
     * @throws IllegalArgumentException si la fecha inicial es posterior a la final
     */
    ResultadoActividad consultarEventos(String idAdministrador, DatosConsultaActividad datos);
}

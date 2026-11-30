package es.uclm.esi.iso2.servidor.administracion.seguimiento;

/**
 * Contrato del CU13 - Generación automática de citas de seguimiento (D-34).
 * <p>
 * Un temporizador del sistema evalúa las prescripciones activas (CU12) y, por cada revisión vencida, crea una
 * necesidad de cita pendiente de asignación (sin duplicar las ya generadas). Admisión las consulta para
 * asignarlas (CU25).
 */
public interface IGeneracionCitasSeguimientoService {

    /**
     * Iniciador del sistema (el temporizador): genera las necesidades de cita de todas las revisiones vencidas
     * a día de hoy. No lleva usuario porque no lo inicia una persona.
     *
     * @return cuántas prescripciones se evaluaron y qué necesidades nuevas se crearon
     */
    ResultadoGeneracionSeguimiento generarNecesidadesVencidas();

    /**
     * Lanza la misma generación a petición de un administrativo (para pruebas manuales y para no esperar al
     * temporizador).
     *
     * @throws SecurityException si el usuario no es administrativo
     */
    ResultadoGeneracionSeguimiento generarAhora(String idAdministrativo);

    /**
     * Necesidades pendientes de asignación, de la fecha prevista más antigua a la más reciente.
     *
     * @throws SecurityException si el usuario no es administrativo
     */
    ResultadoNecesidadesCita consultarPendientes(String idAdministrativo);
}

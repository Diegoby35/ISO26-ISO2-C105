package es.uclm.esi.iso2.servidor.administrador.configuracion;

/**
 * Contrato del servidor para el CU32 - Configurar parámetros del sistema (issues #28, #141 y #140).
 *
 * <p>El administrador del sistema consulta y modifica el catálogo de tipos de prueba y el horario de
 * citación. Los cambios se guardan y se aplican al momento: los demás casos de uso leen el mismo catálogo
 * y la citación (CU25) el mismo horario (D-25).
 */
public interface IConfiguracionSistemaService {

    /**
     * Configuración vigente: los tipos de prueba del catálogo y el horario de citación.
     *
     * @param idAdministrador administrador autenticado que hace la petición
     * @throws SecurityException si el usuario no es administrador del sistema
     */
    ResultadoConfiguracion consultarConfiguracion(String idAdministrador);

    /**
     * Da de alta un tipo de prueba o, si su código ya existe, lo modifica. El código no se puede cambiar
     * porque lo guardan las solicitudes ya creadas.
     *
     * @throws SecurityException        si el usuario no es administrador del sistema
     * @throws IllegalArgumentException si algún dato falta o no es válido
     */
    ResultadoConfiguracion guardarTipoPrueba(String idAdministrador, DatosTipoPrueba datos);

    /**
     * Sustituye el horario de citación. Se aplica a las citas que se programen o reprogramen a partir de
     * ahora; las ya dadas no cambian.
     *
     * @throws SecurityException        si el usuario no es administrador del sistema
     * @throws IllegalArgumentException si faltan los días o las horas, o la apertura no es anterior al cierre
     */
    ResultadoConfiguracion guardarHorarioCitacion(String idAdministrador, DatosHorarioCitacion datos);
}

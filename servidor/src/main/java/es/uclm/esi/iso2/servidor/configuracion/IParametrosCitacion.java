package es.uclm.esi.iso2.servidor.configuracion;

/**
 * Parámetros de citación que configura el administrador (CU32, D-25) y que consulta la citación (CU25).
 * Es de solo lectura: el CU25 no puede cambiarlos.
 */
@FunctionalInterface
public interface IParametrosCitacion {

    /** Horario vigente. Se lee en cada operación, así que un cambio del administrador se aplica al momento. */
    HorarioCitacion horario();
    default int duracionCitaMinutos() { 
        return 15; 
    }
}

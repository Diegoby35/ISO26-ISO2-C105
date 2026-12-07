package es.uclm.esi.iso2.servidor.actividad;

/**
 * Cómo terminó la acción registrada (CU34, D-38). Los eventos denegados y fallidos son los que ayudan al
 * administrador a detectar anomalías o errores.
 */
public enum ResultadoEvento {
    /** La acción se hizo. */
    CORRECTO,
    /** Se rechazó por permisos (o por credenciales, en un inicio de sesión). */
    DENEGADO,
    /** Se rechazó por datos no válidos o por el estado del sistema. */
    FALLIDO
}

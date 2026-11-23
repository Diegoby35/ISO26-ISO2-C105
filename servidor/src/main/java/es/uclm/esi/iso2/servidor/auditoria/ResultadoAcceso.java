package es.uclm.esi.iso2.servidor.auditoria;

/**
 * Resultado de un intento de acceso a datos clínicos (CU35, D-20). Se registran también los accesos
 * DENEGADOS por permisos, porque son los que más ayudan a resolver una reclamación de privacidad.
 */
public enum ResultadoAcceso {
    PERMITIDO,
    DENEGADO
}

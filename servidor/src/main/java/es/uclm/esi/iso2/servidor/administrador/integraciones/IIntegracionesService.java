package es.uclm.esi.iso2.servidor.administrador.integraciones;

/**
 * Contrato del servidor para el CU36 - Gestionar la integración con sistemas hospitalarios (issues #30, #148 y
 * #149).
 *
 * <p>El administrador del sistema configura la conexión con el inicio de sesión único (SSO), la Historia Clínica
 * Electrónica (HCE), Admisión y el RIS/PACS, con el estándar de intercambio de cada uno (DICOM, HL7, FHIR), y
 * consulta su estado y las alertas de fallo. Solo el administrador puede ver o cambiar las conexiones (D-50).
 */
public interface IIntegracionesService {

    /**
     * Estado de cada sistema del hospital y alertas de fallo.
     *
     * @param idAdministrador administrador autenticado que hace la petición
     * @throws SecurityException si el usuario no es administrador del sistema
     */
    ResultadoIntegraciones consultarIntegraciones(String idAdministrador);

    /**
     * Guarda la conexión con un sistema; si ya había una, la sustituye. El cambio queda en la auditoría del
     * sistema (CU34) y el estado vuelve a «sin comprobar» (o «desactivada»).
     *
     * @throws SecurityException        si el usuario no es administrador del sistema
     * @throws IllegalArgumentException si falta algún dato, la dirección no es una URL https, el estándar no es
     *                                  de los que admite el sistema o el tiempo de espera está fuera de rango
     */
    ResultadoIntegraciones guardarConexion(String idAdministrador, DatosConexion datos);

    /**
     * Comprueba ahora las conexiones activas. Cada sistema que no responde queda como «sin conexión», con una
     * alerta y un evento de fallo en la auditoría del sistema (CA3).
     *
     * @throws SecurityException si el usuario no es administrador del sistema
     */
    ResultadoIntegraciones comprobarConexiones(String idAdministrador);
}

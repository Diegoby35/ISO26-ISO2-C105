package es.uclm.esi.iso2.servidor.integracion;

/**
 * Puerto para comprobar si un sistema del hospital responde con la configuración indicada (CU36, D-04, D-50).
 * Mientras no haya acceso a los sistemas reales se usa {@link SistemasHospitalariosSimulados}; el adaptador
 * real se cambiaría en la fábrica sin tocar el servicio.
 */
@FunctionalInterface
public interface IComprobadorConexion {

    /**
     * @param conexion conexión configurada y activa
     * @return true si el sistema responde en el tiempo de espera configurado
     */
    boolean responde(ConexionSistema conexion);
}

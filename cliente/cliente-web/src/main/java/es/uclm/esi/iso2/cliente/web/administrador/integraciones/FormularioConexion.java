package es.uclm.esi.iso2.cliente.web.administrador.integraciones;

import java.util.Map;

import es.uclm.esi.iso2.servidor.integracion.ConexionSistema;

/**
 * Conexión tal y como la escribe el administrador en el formulario del CU36 (texto sin convertir). El cliente no
 * la valida: eso lo hace el servidor (D-13).
 *
 * @param sistema      nombre del sistema elegido (HCE...)
 * @param direccion    URL del servicio
 * @param estandar     nombre del estándar elegido (FHIR...)
 * @param activa       valor de la casilla «activa»; vacío o null si no está marcada
 * @param tiempoEspera segundos de espera, como texto
 */
public record FormularioConexion(String sistema, String direccion, String estandar, String activa,
                                 String tiempoEspera) {

    static final String MARCADA = "si";
    static final String TIEMPO_ESPERA_INICIAL = "10";

    /** Formulario con los campos de una petición; los que no vienen quedan a null. */
    public static FormularioConexion desdeCampos(Map<String, String> campos) {
        return new FormularioConexion(campos.get("sistema"), campos.get("direccion"), campos.get("estandar"),
                campos.get("activa"), campos.get("tiempoEspera"));
    }

    /** Formulario relleno con una conexión guardada, para modificarla. */
    public static FormularioConexion desdeConexion(ConexionSistema conexion) {
        return new FormularioConexion(conexion.sistema().name(), conexion.direccion(), conexion.estandar().name(),
                conexion.activa() ? MARCADA : null, String.valueOf(conexion.tiempoEsperaSegundos()));
    }

    /** Formulario para configurar un sistema todavía sin conexión: activa y con el tiempo de espera inicial. */
    public static FormularioConexion nuevo(String sistema) {
        return new FormularioConexion(sistema, null, null, MARCADA, TIEMPO_ESPERA_INICIAL);
    }
}

package es.uclm.esi.iso2.servidor.administrador.integraciones;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.integracion.ConexionSistema;
import es.uclm.esi.iso2.servidor.integracion.EstadoConexion;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;

/**
 * Situación de un sistema del hospital en la pantalla del administrador (CU36).
 *
 * @param sistema  sistema del hospital
 * @param conexion configuración guardada; null si todavía no se ha configurado
 * @param estado   estado de la conexión
 */
public record EstadoIntegracion(SistemaHospitalario sistema, ConexionSistema conexion, EstadoConexion estado) {

    public EstadoIntegracion {
        Objects.requireNonNull(sistema);
        Objects.requireNonNull(estado);
    }
}

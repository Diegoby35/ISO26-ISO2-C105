package es.uclm.esi.iso2.servidor.integracion;

import java.util.Objects;

/** Estado de la conexión con un sistema del hospital, tal como lo ve el administrador (CU36, D-50). */
public enum EstadoConexion {
    SIN_CONFIGURAR("Sin configurar"),
    DESACTIVADA("Desactivada"),
    SIN_COMPROBAR("Sin comprobar"),
    CONECTADA("Conectada"),
    SIN_CONEXION("Sin conexión");

    private final String descripcion;

    EstadoConexion(String descripcion) {
        this.descripcion = Objects.requireNonNull(descripcion);
    }

    /** Nombre legible del estado, para mostrarlo al administrador. */
    public String descripcion() {
        return descripcion;
    }
}

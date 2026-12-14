package es.uclm.esi.iso2.servidor.actividad;

import java.util.Objects;

/**
 * Tipos de evento que registra la auditoría del sistema (CU34, D-38). Es el filtro "por evento" de la
 * consulta del administrador. Cada tipo pertenece a una {@link CategoriaEvento} y tiene un nombre legible
 * para la pantalla.
 */
public enum TipoEventoSistema {
    INICIO_SESION(CategoriaEvento.SESION, "Inicio de sesión"),
    CIERRE_SESION(CategoriaEvento.SESION, "Cierre de sesión"),
    CAMBIO_ROL(CategoriaEvento.ADMINISTRACION, "Cambio de rol"),
    CAMBIO_PERMISOS(CategoriaEvento.ADMINISTRACION, "Cambio de permisos"),
    CAMBIO_CONFIGURACION(CategoriaEvento.ADMINISTRACION, "Cambio de configuración"),
    CONSULTA_AUDITORIA(CategoriaEvento.ADMINISTRACION, "Consulta de auditoría"),
    /** El administrador genera o descarga un reporte de uso (CU38, D-55). */
    GENERACION_REPORTE(CategoriaEvento.ADMINISTRACION, "Generación de reporte de uso"),
    /** Un sistema del hospital no respondió (CU36, D-50). */
    FALLO_INTEGRACION(CategoriaEvento.INTEGRACION, "Fallo de integración");

    private final CategoriaEvento categoria;
    private final String descripcion;

    TipoEventoSistema(CategoriaEvento categoria, String descripcion) {
        this.categoria = Objects.requireNonNull(categoria);
        this.descripcion = Objects.requireNonNull(descripcion);
    }

    public CategoriaEvento categoria() {
        return categoria;
    }

    /** Nombre legible del tipo, para mostrarlo al administrador. */
    public String descripcion() {
        return descripcion;
    }
}

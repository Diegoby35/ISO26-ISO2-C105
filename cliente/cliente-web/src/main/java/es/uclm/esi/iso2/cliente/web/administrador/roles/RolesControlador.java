package es.uclm.esi.iso2.cliente.web.administrador.roles;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administrador.roles.RespuestaRoles.TipoError;
import es.uclm.esi.iso2.servidor.IGestionRolesService;
import es.uclm.esi.iso2.servidor.Rol;

/**
 * Controlador del CU33 en el cliente web. Convierte el texto que introduce el administrador, llama al
 * contrato del servidor y traduce el resultado o el error a una {@link RespuestaRoles} para la vista.
 * Tras cada cambio vuelve a buscar los usuarios con el mismo filtro, para mostrar su estado actualizado.
 * No sustituye las validaciones ni los permisos del servidor (D-13).
 */
public class RolesControlador {

    private final IGestionRolesService servicio;

    public RolesControlador(IGestionRolesService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaRoles buscar(String idAdministrador, String filtroNombre) {
        return llamar(() -> RespuestaRoles.correcta(servicio.buscarUsuarios(idAdministrador, filtroNombre), null));
    }

    public RespuestaRoles cambiarRol(String idAdministrador, String idUsuario, String rol, String filtroNombre) {
        return llamar(() -> {
            servicio.asignarOModificarRol(idAdministrador, idUsuario, aRol(rol));
            return RespuestaRoles.correcta(servicio.buscarUsuarios(idAdministrador, filtroNombre),
                    "Rol de " + idUsuario + " actualizado.");
        });
    }

    public RespuestaRoles asignarPermiso(String idAdministrador, String idUsuario, String permiso,
                                         String filtroNombre) {
        return llamar(() -> {
            servicio.asignarPermiso(idAdministrador, idUsuario, permiso);
            return RespuestaRoles.correcta(servicio.buscarUsuarios(idAdministrador, filtroNombre),
                    "Permiso asignado a " + idUsuario + ".");
        });
    }

    public RespuestaRoles revocarPermiso(String idAdministrador, String idUsuario, String permiso,
                                         String filtroNombre) {
        return llamar(() -> {
            servicio.revocarPermiso(idAdministrador, idUsuario, permiso);
            return RespuestaRoles.correcta(servicio.buscarUsuarios(idAdministrador, filtroNombre),
                    "Permiso revocado a " + idUsuario + ".");
        });
    }

    private static RespuestaRoles llamar(Supplier<RespuestaRoles> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaRoles.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaRoles.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaRoles.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Rol elegido; si no se reconoce se envía null y es el servidor quien lo rechaza. */
    private static Rol aRol(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Rol.valueOf(texto.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}

package es.uclm.esi.iso2.cliente.web.administrador.roles;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.util.Comparator;
import java.util.List;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.Usuario;

/**
 * Vista del CU33: el buscador de usuarios y la tabla de usuarios con su rol y sus permisos, con los
 * formularios para cambiarlos. Todo texto que viene de fuera se escapa antes de insertarlo en la página.
 */
public final class VistaRolesHtml {

    private VistaRolesHtml() {
    }

    /**
     * Buscador de usuarios por nombre.
     *
     * @param idAdministrador administrador, para dejarlo rellenado
     * @param filtro          filtro por nombre, para dejarlo rellenado
     */
    public static String buscador(String idAdministrador, String filtro) {
        return cabecera("Roles y permisos") + formularioBusqueda(idAdministrador, filtro) + pie();
    }

    /**
     * Usuarios que cumplen el filtro, con los formularios para cambiar su rol y sus permisos.
     *
     * @param idAdministrador administrador que opera, para reenviarlo con cada acción
     * @param filtro          filtro de la búsqueda, para volver a la misma lista tras cada cambio
     * @param respuesta       usuarios devueltos por el servidor, o el error
     */
    public static String usuarios(String idAdministrador, String filtro, RespuestaRoles respuesta) {
        StringBuilder html = new StringBuilder(cabecera("Roles y permisos"));
        if (!respuesta.esCorrecta()) {
            return html.append(error(respuesta))
                    .append("<p><a href=\"").append(enlaceUsuarios(idAdministrador, filtro))
                    .append("\">Volver a la lista</a></p>\n").append(formularioBusqueda(idAdministrador, filtro))
                    .append(pie()).toString();
        }
        if (respuesta.aviso() != null) {
            html.append(PaginaHtml.aviso(respuesta.aviso()));
        }
        html.append(formularioBusqueda(idAdministrador, filtro));
        List<Usuario> usuarios = respuesta.usuarios().stream()
                .sorted(Comparator.comparing(Usuario::getIdUsuario)).toList();
        if (usuarios.isEmpty()) {
            return html.append("<p>Ningún usuario cumple el filtro.</p>\n").append(pie()).toString();
        }
        html.append("<table>\n<tr><th>Usuario</th><th>Nombre</th><th>Activo</th><th>Rol</th>")
                .append("<th>Permisos</th><th>Añadir permiso</th></tr>\n");
        for (Usuario usuario : usuarios) {
            html.append("<tr><td>").append(escapar(usuario.getIdUsuario())).append("</td><td>")
                    .append(escapar(usuario.getNombre())).append("</td><td>")
                    .append(usuario.isActivo() ? "Sí" : "No").append("</td><td>")
                    .append(formularioRol(idAdministrador, filtro, usuario)).append("</td><td>")
                    .append(permisos(idAdministrador, filtro, usuario)).append("</td><td>")
                    .append(formularioPermiso(idAdministrador, filtro, usuario.getIdUsuario()))
                    .append("</td></tr>\n");
        }
        return html.append("</table>\n").append(pie()).toString();
    }

    /** Enlace a la lista de usuarios con un filtro. Lo pueden usar otros casos de uso del administrador. */
    public static String enlaceUsuarios(String idAdministrador, String filtro) {
        return RolesHttp.RUTA_ROLES + "?idAdministrador=" + url(idAdministrador) + "&amp;filtro=" + url(filtro);
    }

    private static String formularioBusqueda(String idAdministrador, String filtro) {
        return "<form method=\"get\" action=\"" + RolesHttp.RUTA_ROLES + "\">\n"
                + campo("idAdministrador", "Administrador (identificador del SSO simulado)", idAdministrador)
                + campo("filtro", "Nombre contiene (vacío para ver todos)", filtro)
                + "<button type=\"submit\">Buscar usuarios</button>\n</form>\n";
    }

    private static String formularioRol(String idAdministrador, String filtro, Usuario usuario) {
        StringBuilder form = new StringBuilder("<form method=\"post\" action=\"").append(RolesHttp.RUTA_CAMBIAR_ROL)
                .append("\">").append(ocultos(idAdministrador, filtro, usuario.getIdUsuario()))
                .append("<select name=\"rol\" aria-label=\"Rol de ").append(escapar(usuario.getIdUsuario()))
                .append("\">");
        for (Rol rol : Rol.values()) {
            form.append("<option value=\"").append(rol).append('"')
                    .append(rol == usuario.getRol() ? " selected" : "").append('>').append(rol).append("</option>");
        }
        return form.append("</select><button type=\"submit\">Cambiar</button></form>").toString();
    }

    private static String permisos(String idAdministrador, String filtro, Usuario usuario) {
        if (usuario.getPermisos().isEmpty()) {
            return "Sin permisos";
        }
        StringBuilder html = new StringBuilder();
        for (String permiso : usuario.getPermisos().stream().sorted().toList()) {
            html.append("<form method=\"post\" action=\"").append(RolesHttp.RUTA_REVOCAR_PERMISO).append("\">")
                    .append(ocultos(idAdministrador, filtro, usuario.getIdUsuario()))
                    .append(oculto("permiso", permiso)).append(escapar(permiso))
                    .append(" <button type=\"submit\">Revocar</button></form>");
        }
        return html.toString();
    }

    private static String formularioPermiso(String idAdministrador, String filtro, String idUsuario) {
        return "<form method=\"post\" action=\"" + RolesHttp.RUTA_ASIGNAR_PERMISO + "\">"
                + ocultos(idAdministrador, filtro, idUsuario)
                + "<input name=\"permiso\" type=\"text\" aria-label=\"Permiso para " + escapar(idUsuario) + "\">"
                + "<button type=\"submit\">Añadir</button></form>";
    }

    private static String ocultos(String idAdministrador, String filtro, String idUsuario) {
        return oculto("idAdministrador", idAdministrador) + oculto("filtro", filtro) + oculto("idUsuario", idUsuario);
    }

    private static String error(RespuestaRoles respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        return PaginaHtml.error(titulo, respuesta.mensaje());
    }
}

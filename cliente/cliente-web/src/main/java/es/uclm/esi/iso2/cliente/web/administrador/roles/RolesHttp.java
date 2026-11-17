package es.uclm.esi.iso2.cliente.web.administrador.roles;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU33. {@code AplicacionClienteWeb} registra esta ruta junto a las de
 * los demás casos de uso (D-17).
 */
public final class RolesHttp {

    public static final String RUTA_ROLES = "/roles";
    public static final String RUTA_CAMBIAR_ROL = RUTA_ROLES + "/rol";
    public static final String RUTA_ASIGNAR_PERMISO = RUTA_ROLES + "/permisos/asignar";
    public static final String RUTA_REVOCAR_PERMISO = RUTA_ROLES + "/permisos/revocar";

    private RolesHttp() {
    }

    /**
     * GET sin administrador muestra el buscador; GET con administrador lista los usuarios que cumplen el
     * filtro; POST a /rol, /permisos/asignar o /permisos/revocar hace el cambio y vuelve a listar.
     */
    public static void atender(HttpExchange intercambio, RolesControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdministrador = campos.get("idAdministrador");
        String filtro = campos.get("filtro");
        String idUsuario = campos.get("idUsuario");
        String html;
        if (post && RUTA_CAMBIAR_ROL.equals(ruta)) {
            html = VistaRolesHtml.usuarios(idAdministrador, filtro,
                    controlador.cambiarRol(idAdministrador, idUsuario, campos.get("rol"), filtro));
        } else if (post && RUTA_ASIGNAR_PERMISO.equals(ruta)) {
            html = VistaRolesHtml.usuarios(idAdministrador, filtro,
                    controlador.asignarPermiso(idAdministrador, idUsuario, campos.get("permiso"), filtro));
        } else if (post && RUTA_REVOCAR_PERMISO.equals(ruta)) {
            html = VistaRolesHtml.usuarios(idAdministrador, filtro,
                    controlador.revocarPermiso(idAdministrador, idUsuario, campos.get("permiso"), filtro));
        } else if (estaVacio(idAdministrador)) {
            html = VistaRolesHtml.buscador(idAdministrador, filtro);
        } else {
            html = VistaRolesHtml.usuarios(idAdministrador, filtro, controlador.buscar(idAdministrador, filtro));
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

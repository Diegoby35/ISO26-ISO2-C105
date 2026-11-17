package es.uclm.esi.iso2.cliente.web.administrador.roles;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administrador.roles.RespuestaRoles.TipoError;
import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.Usuario;

/** Tests de la vista HTML del CU33. */
@DisplayName("CU33 cliente - Vista HTML de roles y permisos")
class VistaRolesHtmlTest {

    private static final Usuario MEDICA = new Usuario("MED-1", "Médica <Ana>", Rol.MEDICO, true,
            Set.of("SOLICITAR_PRUEBAS", "VER_INFORMES"));
    private static final Usuario INACTIVO = new Usuario("ADMVO-9", "Baja", Rol.ADMINISTRATIVO, false, Set.of());

    @Test
    @DisplayName("El buscador conserva y escapa el administrador y el filtro")
    void buscador() {
        // Ejecutar
        String html = VistaRolesHtml.buscador("ADMIN-1", "\"a\"");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/roles\">")),
                () -> assertTrue(html.contains("value=\"ADMIN-1\"")),
                () -> assertTrue(html.contains("value=\"&quot;a&quot;\"")));
    }

    @Test
    @DisplayName("Cada usuario aparece ordenado, escapado y con sus formularios de rol y permisos")
    void usuarios() {
        // Ejecutar
        String html = VistaRolesHtml.usuarios("ADMIN-1", "a",
                RespuestaRoles.correcta(List.of(MEDICA, INACTIVO), "Rol de MED-1 actualizado."));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("role=\"status\">Rol de MED-1 actualizado.")),
                () -> assertTrue(html.indexOf("ADMVO-9") < html.indexOf("MED-1</td>")),
                () -> assertTrue(html.contains("Médica &lt;Ana&gt;")),
                () -> assertFalse(html.contains("<Ana>")),
                () -> assertTrue(html.contains("<option value=\"MEDICO\" selected>")),
                () -> assertTrue(html.contains("action=\"/roles/rol\"")),
                () -> assertTrue(html.contains("action=\"/roles/permisos/asignar\"")),
                () -> assertTrue(html.contains("<input type=\"hidden\" name=\"permiso\" value=\"VER_INFORMES\">")),
                () -> assertTrue(html.contains("<input type=\"hidden\" name=\"filtro\" value=\"a\">")),
                () -> assertTrue(html.contains("<td>No</td>")),
                () -> assertTrue(html.contains("Sin permisos")));
    }

    @Test
    @DisplayName("VL: sin usuarios que cumplan el filtro lo indica")
    void sinUsuarios() {
        // Ejecutar
        String html = VistaRolesHtml.usuarios("ADMIN-1", "zz", RespuestaRoles.correcta(List.of(), null));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Ningún usuario cumple el filtro.")),
                () -> assertFalse(html.contains("role=\"status\"")));
    }

    @Test
    @DisplayName("ERR: cada tipo de error tiene su título y un enlace para volver a la lista")
    void errores() {
        // Ejecutar
        String permisos = VistaRolesHtml.usuarios("MED 1", null, RespuestaRoles.error(TipoError.PERMISOS, "<No>"));
        String datos = VistaRolesHtml.usuarios("ADMIN-1", null, RespuestaRoles.error(TipoError.VALIDACION, "No"));
        String conflicto = VistaRolesHtml.usuarios("ADMIN-1", null, RespuestaRoles.error(TipoError.CONFLICTO, "No"));
        // Comprobar
        assertAll(
                () -> assertTrue(permisos.contains("Sin permisos:</strong> &lt;No&gt;")),
                () -> assertTrue(permisos.contains("href=\"/roles?idAdministrador=MED+1&amp;filtro=\"")),
                () -> assertTrue(datos.contains("Revise los datos")),
                () -> assertTrue(conflicto.contains("No se puede realizar la operación")));
    }
}

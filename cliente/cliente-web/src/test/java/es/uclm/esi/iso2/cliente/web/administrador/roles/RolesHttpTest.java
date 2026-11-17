package es.uclm.esi.iso2.cliente.web.administrador.roles;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.FabricaGestionRoles;

/**
 * Tests de la atención de peticiones HTTP del CU33. Las peticiones se simulan con el HttpExchange falso
 * común; el servicio es el de la fábrica con usuarios de ejemplo.
 */
@DisplayName("CU33 cliente - Atención de peticiones HTTP de roles y permisos")
class RolesHttpTest {

    private final RolesControlador controlador = new RolesControlador(FabricaGestionRoles.crearConDatosDeEjemplo());

    private String atender(IntercambioFalso intercambio) throws IOException {
        RolesHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin administrador muestra solo el buscador")
    void buscador() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/roles"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Buscar usuarios")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("GET con administrador lista los usuarios que cumplen el filtro")
    void listar() throws IOException {
        // Ejecutar
        String todos = atender(IntercambioFalso.get("/roles?idAdministrador=ADMIN-1"));
        String medicos = atender(IntercambioFalso.get("/roles?idAdministrador=ADMIN-1&filtro=M%C3%A9dic"));
        // Comprobar
        assertAll(
                () -> assertTrue(todos.contains("PAC-1") && todos.contains("ADMVO-1")),
                () -> assertTrue(medicos.contains("MED-1") && medicos.contains("MED-2")),
                () -> assertFalse(medicos.contains("PAC-1</td>")));
    }

    @Test
    @DisplayName("POST a /rol, /permisos/asignar y /permisos/revocar cambian el usuario y vuelven a listar")
    void cambios() throws IOException {
        // Ejecutar
        String rol = atender(IntercambioFalso.post("/roles/rol",
                "idAdministrador=ADMIN-1&filtro=&idUsuario=MED-2&rol=ADMINISTRATIVO"));
        String asignado = atender(IntercambioFalso.post("/roles/permisos/asignar",
                "idAdministrador=ADMIN-1&filtro=&idUsuario=MED-2&permiso=GESTION_CITAS"));
        String revocado = atender(IntercambioFalso.post("/roles/permisos/revocar",
                "idAdministrador=ADMIN-1&filtro=&idUsuario=MED-2&permiso=SOLICITAR_PRUEBAS"));
        // Comprobar
        assertAll(
                () -> assertTrue(rol.contains("Rol de MED-2 actualizado.")),
                () -> assertTrue(asignado.contains("Permiso asignado a MED-2.")),
                () -> assertTrue(asignado.contains("value=\"GESTION_CITAS\">GESTION_CITAS")),
                () -> assertTrue(revocado.contains("Permiso revocado a MED-2.")));
    }

    @Test
    @DisplayName("ERR: los errores del servidor se muestran en la página")
    void errores() throws IOException {
        assertAll(
                () -> assertTrue(atender(IntercambioFalso.get("/roles?idAdministrador=MED-1")).contains("Sin permisos")),
                () -> assertTrue(atender(IntercambioFalso.post("/roles/rol",
                        "idAdministrador=ADMIN-1&idUsuario=NADIE&rol=MEDICO")).contains("Revise los datos")),
                () -> assertTrue(atender(IntercambioFalso.post("/roles/rol",
                        "idAdministrador=ADMIN-1&idUsuario=ADMIN-1&rol=MEDICO"))
                        .contains("No se puede realizar la operación")));
    }
}

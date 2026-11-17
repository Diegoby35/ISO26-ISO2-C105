package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests de la fábrica del CU33 con usuarios de ejemplo. */
@DisplayName("CU33 - Fábrica con datos de ejemplo")
class FabricaGestionRolesTest {

    @Test
    @DisplayName("Monta un servicio con cinco usuarios de todos los roles, gestionado por el administrador")
    void datosDeEjemplo() {
        // Ejecutar
        IGestionRolesService servicio = FabricaGestionRoles.crearConDatosDeEjemplo();
        List<Usuario> usuarios = servicio.buscarUsuarios(FabricaGestionRoles.ADMINISTRADOR_EJEMPLO, "");
        // Comprobar
        assertAll(
                () -> assertEquals(5, usuarios.size()),
                () -> assertEquals(Rol.values().length,
                        usuarios.stream().map(Usuario::getRol).distinct().count()),
                () -> assertThrows(SecurityException.class, () -> servicio.buscarUsuarios("MED-1", "")));
    }
}

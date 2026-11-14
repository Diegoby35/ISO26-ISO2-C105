package es.uclm.esi.iso2.servidor.cu33;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GestionRolesServiceTest {

    private IGestionRolesService service;

    @BeforeEach
    void setUp() {
        List<Usuario> usuarios = List.of(
                new Usuario("ADM-1", "Admin Principal", Rol.ADMINISTRADOR, true, Set.of("GESTION_ROLES")),
                new Usuario("MED-1", "Medico Uno", Rol.MEDICO, true, Set.of("VER_SOLICITUDES")),
                new Usuario("PAC-1", "Paciente Uno", Rol.PACIENTE, true, Set.of("VER_CITAS"))
        );
        service = new GestionRolesServiceImpl(usuarios);
    }

    @Test
    void noAdministradorNoPuedeGestionarRoles() {
        assertThrows(SecurityException.class, () ->
                service.asignarOModificarRol("MED-1", "PAC-1", Rol.ADMINISTRATIVO));
    }

    @Test
    void noSePuedeDejarElSistemaSinAdministradorActivo() {
        assertThrows(IllegalStateException.class, () ->
                service.asignarOModificarRol("ADM-1", "ADM-1", Rol.MEDICO));
    }

    @Test
    void administradorPuedeCambiarRolYPermisos() {
        service.asignarOModificarRol("ADM-1", "MED-1", Rol.ADMINISTRATIVO);
        service.asignarPermiso("ADM-1", "MED-1", "GESTION_CITAS");
        Usuario med = service.buscarUsuarios("ADM-1", "Medico Uno").get(0);
        assertEquals(Rol.ADMINISTRATIVO, med.getRol());
        assertTrue(med.getPermisos().contains("GESTION_CITAS"));
    }
}

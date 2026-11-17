package es.uclm.esi.iso2.servidor;

import java.util.List;
import java.util.Set;

/**
 * Monta el servicio del CU33 con usuarios de ejemplo ficticios (D-08).
 * Es el punto de entrada que usan los clientes mientras la comunicación sea simulada (D-13).
 */
public final class FabricaGestionRoles {

    public static final String ADMINISTRADOR_EJEMPLO = "ADMIN-1";

    private FabricaGestionRoles() {
    }

    public static IGestionRolesService crearConDatosDeEjemplo() {
        return new GestionRolesServiceImpl(List.of(
                new Usuario(ADMINISTRADOR_EJEMPLO, "Administradora del sistema", Rol.ADMINISTRADOR, true,
                        Set.of("GESTION_ROLES")),
                new Usuario("ADMVO-1", "Administrativo de admisión", Rol.ADMINISTRATIVO, true,
                        Set.of("GESTION_CITAS")),
                new Usuario("MED-1", "Médica de radiología", Rol.MEDICO, true, Set.of("SOLICITAR_PRUEBAS")),
                new Usuario("MED-2", "Médico de traumatología", Rol.MEDICO, true, Set.of("SOLICITAR_PRUEBAS")),
                new Usuario("PAC-1", "Paciente de ejemplo", Rol.PACIENTE, true, Set.of("VER_CITAS"))));
    }
}

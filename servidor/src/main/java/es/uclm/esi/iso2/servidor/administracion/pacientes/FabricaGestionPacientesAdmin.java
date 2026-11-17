package es.uclm.esi.iso2.servidor.administracion.pacientes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.paciente.PacienteRepositoryEnMemoria;

/** Construye el servicio del CU23 con el repositorio y las credenciales de ejemplo. */
public final class FabricaGestionPacientesAdmin {

    public static final String ADMINISTRATIVO_EJEMPLO = "ADM-1";

    private FabricaGestionPacientesAdmin() {
    }

    public static IPacienteRepository crearRepositorioConDatosDeEjemplo() {
        PacienteRepositoryEnMemoria repositorio = new PacienteRepositoryEnMemoria(Map.of(
                "PAC-1", Set.of("MED-1"),
                "PAC-2", Set.of("MED-2"),
                "PAC-3", Set.of("MED-1", "MED-2")));
        repositorio.darAlta(new FichaPaciente(
                "PAC-1", "00000000T", "Ana", "Ejemplo", LocalDate.of(1980, 1, 1), "", ""));
        repositorio.darAlta(new FichaPaciente(
                "PAC-2", "00000001R", "Luis", "Demostracion", LocalDate.of(1975, 5, 12), "", ""));
        repositorio.darAlta(new FichaPaciente(
                "PAC-3", "00000002W", "Sofia", "Muestra", LocalDate.of(1990, 9, 23), "", ""));
        return repositorio;
    }

    public static IGestionPacientesAdminService crear(IPacienteRepository repositorio) {
        return new GestionPacientesAdminServiceImpl(
                repositorio,
                idUsuario -> ADMINISTRATIVO_EJEMPLO.equals(idUsuario),
                Clock.systemDefaultZone());
    }
}

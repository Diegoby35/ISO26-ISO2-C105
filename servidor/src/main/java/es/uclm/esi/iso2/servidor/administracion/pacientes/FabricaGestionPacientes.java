package es.uclm.esi.iso2.servidor.administracion.pacientes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.paciente.PacienteRepositoryEnMemoria;

/**
 * Monta el servicio del CU23 con las implementaciones en memoria y pacientes de ejemplo ficticios (D-08). Es
 * el punto de entrada que usan los clientes mientras la comunicación sea simulada (D-13).
 */
public final class FabricaGestionPacientes {

    /** El mismo administrativo de ejemplo que en el CU25 y el CU33. */
    public static final String ADMINISTRATIVO_EJEMPLO = "ADMVO-1";

    private FabricaGestionPacientes() {
    }

    public static IGestionPacientesService crearConDatosDeEjemplo() {
        return crear(repositorioDeEjemplo(), Clock.systemDefaultZone());
    }

    /**
     * Servicio sobre un repositorio que ya tiene sus datos, para compartirlo con los demás casos de uso que
     * comprueban pacientes (CU11 y CU18) y para probarlo con una fecha fija.
     */
    public static IGestionPacientesService crear(IPacienteRepository pacientes, Clock reloj) {
        return new GestionPacientesServiceImpl(pacientes,
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMINISTRATIVO_EJEMPLO)), reloj);
    }

    /** Los pacientes del resto de datos de ejemplo, con los mismos médicos a cargo que en el CU11 (D-11). */
    public static IPacienteRepository repositorioDeEjemplo() {
        IPacienteRepository pacientes = new PacienteRepositoryEnMemoria(Map.of(
                "PAC-1", Set.of("MED-1"),
                "PAC-2", Set.of("MED-2"),
                "PAC-3", Set.of("MED-1", "MED-2")));
        pacientes.darDeAlta(new FichaPaciente("PAC-1", new DocumentoIdentidad("00000000T"), "Ana", "Ejemplo Uno",
                LocalDate.of(1980, 1, 1), "600000001", "ana@example.org"));
        pacientes.darDeAlta(new FichaPaciente("PAC-2", new DocumentoIdentidad("00000001R"), "Luis", "Ejemplo Dos",
                LocalDate.of(1975, 5, 12), "", ""));
        pacientes.darDeAlta(new FichaPaciente("PAC-3", new DocumentoIdentidad("X0000000T"), "Sofía", "Ejemplo Tres",
                LocalDate.of(1990, 9, 23), "", "sofia@example.org"));
        return pacientes;
    }
}

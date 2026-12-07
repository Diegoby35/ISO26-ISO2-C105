package es.uclm.esi.iso2.servidor.administracion.bajas;

import java.time.Clock;
import java.util.Set;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;

/**
 * Monta el servicio del CU24 con las implementaciones en memoria. Usa los mismos pacientes y el mismo
 * administrativo de ejemplo que el CU23, para que una baja se vea al momento en su listado (D-37).
 */
public final class FabricaBajaPacientes {

    public static final String ADMINISTRATIVO_EJEMPLO = FabricaGestionPacientes.ADMINISTRATIVO_EJEMPLO;

    private FabricaBajaPacientes() {
    }

    public static IBajaPacientesService crearConDatosDeEjemplo() {
        return crear(FabricaGestionPacientes.repositorioDeEjemplo(), Clock.systemDefaultZone());
    }

    /** Servicio sobre el repositorio compartido de pacientes, y con una fecha fija para probarlo. */
    public static IBajaPacientesService crear(IPacienteRepository pacientes, Clock reloj) {
        return new BajaPacientesServiceImpl(pacientes,
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMINISTRATIVO_EJEMPLO)), reloj);
    }
}

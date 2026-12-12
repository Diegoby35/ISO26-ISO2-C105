package es.uclm.esi.iso2.servidor.administracion.incidencias;

import java.time.Clock;
import java.util.Set;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaPacienteRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.incidencias.FabricaComunicacionIncidencias;

/**
 * Monta el servicio del CU08 (parte de Admisión) con el administrativo de ejemplo {@link #ADMINISTRATIVO_EJEMPLO}
 * (ADMVO-1, el mismo que en los demás casos de uso de Admisión) y las incidencias de ejemplo del paciente
 * ({@link FabricaComunicacionIncidencias}).
 */
public final class FabricaGestionIncidenciasPaciente {

    public static final String ADMINISTRATIVO_EJEMPLO = FabricaGestionCitasAdmin.ADMINISTRATIVO_EJEMPLO;

    private FabricaGestionIncidenciasPaciente() {
    }

    public static IGestionIncidenciasPacienteService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new IncidenciaPacienteRepositoryEnMemoria(),
                Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe las citas y el registro de incidencias compartidos con la parte del paciente. Si las
     * incidencias de ejemplo ya están (porque se montó antes la parte del paciente), no se repiten.
     */
    public static IGestionIncidenciasPacienteService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                            IIncidenciaPacienteRepository incidencias,
                                                                            Clock reloj) {
        FabricaComunicacionIncidencias.guardarDatosDeEjemplo(citas, incidencias, reloj);
        return new GestionIncidenciasPacienteServiceImpl(
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMINISTRATIVO_EJEMPLO)), incidencias, citas, reloj);
    }
}

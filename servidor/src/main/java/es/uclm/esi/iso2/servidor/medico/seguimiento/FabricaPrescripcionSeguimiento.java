package es.uclm.esi.iso2.servidor.medico.seguimiento;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.IPrescripcionSeguimientoRepository;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

/**
 * Monta el servicio del CU12 con las implementaciones en memoria y datos de ejemplo ficticios (D-08), para
 * el cliente mientras la comunicación sea simulada (D-13). Los médicos y pacientes son los mismos que en el
 * CU11: MED-1 tiene a cargo a PAC-1 y PAC-3, y MED-2 a PAC-2 y PAC-3.
 */
public final class FabricaPrescripcionSeguimiento {

    public static final String MEDICO_EJEMPLO = "MED-1";
    public static final String OTRO_MEDICO_EJEMPLO = "MED-2";
    public static final String PACIENTE_EJEMPLO = "PAC-1";
    /** Prescripción de ejemplo de PAC-1, de MED-1, para ver el listado sin crear nada antes. */
    public static final String PRESCRIPCION_EJEMPLO = "PSG-EJ-1";

    private FabricaPrescripcionSeguimiento() {
    }

    public static IPrescripcionSeguimientoService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new PrescripcionSeguimientoRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), registroDeEjemplo(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe los repositorios compartidos: el catálogo del CU32 (D-25) y el registro de
     * pacientes del CU23 (D-21). Añade la prescripción de ejemplo si el repositorio no la tiene.
     */
    public static IPrescripcionSeguimientoService crearConDatosDeEjemplo(IPrescripcionSeguimientoRepository repositorio,
                                                                         ICatalogoPruebas catalogo,
                                                                         IRegistroPacientes registroPacientes,
                                                                         Clock reloj) {
        if (repositorio.buscarPorId(PRESCRIPCION_EJEMPLO).isEmpty()) {
            LocalDate hoy = LocalDate.now(reloj);
            repositorio.guardar(new PrescripcionSeguimiento(PRESCRIPCION_EJEMPLO, PACIENTE_EJEMPLO, MEDICO_EJEMPLO,
                    "RX-TORAX", MotivoSeguimiento.CONTROL_NODULOS, "Nódulo pulmonar de 6 mm (dato ficticio)",
                    new Periodicidad(6, UnidadPeriodicidad.MESES, 4), hoy.plusMonths(1),
                    LocalDateTime.now(reloj), EstadoPrescripcion.ACTIVA));
        }
        return new PrescripcionSeguimientoServiceImpl(
                new ControlAccesoMedicoEnMemoria(Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)),
                registroPacientes, catalogo, repositorio, reloj);
    }

    /** Registro de pacientes de ejemplo, igual que el del CU11. */
    public static IRegistroPacientes registroDeEjemplo() {
        return new RegistroPacientesEnMemoria(Map.of(
                "PAC-1", Set.of(MEDICO_EJEMPLO),
                "PAC-2", Set.of(OTRO_MEDICO_EJEMPLO),
                "PAC-3", Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)));
    }
}

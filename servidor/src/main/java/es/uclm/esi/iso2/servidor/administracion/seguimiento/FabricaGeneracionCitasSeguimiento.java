package es.uclm.esi.iso2.servidor.administracion.seguimiento;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.medico.seguimiento.FabricaPrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.necesidadcita.INecesidadCitaRepository;
import es.uclm.esi.iso2.servidor.necesidadcita.NecesidadCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.IPrescripcionSeguimientoRepository;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

/**
 * Monta el servicio del CU13 con implementaciones en memoria y datos de ejemplo ficticios (D-08, D-13).
 * Añade dos prescripciones: una activa con tres revisiones ya vencidas ({@link #PRESCRIPCION_VENCIDA}) y otra
 * finalizada que no debe generar nada ({@link #PRESCRIPCION_FINALIZADA}).
 */
public final class FabricaGeneracionCitasSeguimiento {

    public static final String ADMINISTRATIVO_EJEMPLO = FabricaGestionPacientes.ADMINISTRATIVO_EJEMPLO;
    public static final String PRESCRIPCION_VENCIDA = "PSG-EJ-VENCIDA";
    public static final String PRESCRIPCION_FINALIZADA = "PSG-EJ-FINALIZADA";

    private FabricaGeneracionCitasSeguimiento() {
    }

    public static IGeneracionCitasSeguimientoService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new PrescripcionSeguimientoRepositoryEnMemoria(),
                new NecesidadCitaRepositoryEnMemoria(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                FabricaPrescripcionSeguimiento.registroDeEjemplo(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe los repositorios compartidos y el reloj (D-17): las prescripciones del CU12, el
     * catálogo del CU32 y el registro de pacientes del CU23.
     */
    public static IGeneracionCitasSeguimientoService crearConDatosDeEjemplo(
            IPrescripcionSeguimientoRepository prescripciones, INecesidadCitaRepository necesidades,
            ICatalogoPruebas catalogo, IRegistroPacientes registroPacientes, Clock reloj) {
        poblarDatosDeEjemplo(prescripciones, reloj);
        return new GeneracionCitasSeguimientoServiceImpl(
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMINISTRATIVO_EJEMPLO)),
                prescripciones, necesidades, registroPacientes, catalogo, reloj);
    }

    public static void poblarDatosDeEjemplo(IPrescripcionSeguimientoRepository prescripciones, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (prescripciones.buscarPorId(PRESCRIPCION_VENCIDA).isEmpty()) {
            prescripciones.guardar(new PrescripcionSeguimiento(PRESCRIPCION_VENCIDA, "PAC-3", "MED-1",
                    "ECO-ABD", MotivoSeguimiento.CRIBADO, "Dato ficticio",
                    new Periodicidad(1, UnidadPeriodicidad.MESES, 3), hoy.minusMonths(2),
                    ahora.minusMonths(2), EstadoPrescripcion.ACTIVA));
        }
        if (prescripciones.buscarPorId(PRESCRIPCION_FINALIZADA).isEmpty()) {
            prescripciones.guardar(new PrescripcionSeguimiento(PRESCRIPCION_FINALIZADA, "PAC-1", "MED-1",
                    "RX-TORAX", MotivoSeguimiento.CONTROL_NODULOS, "Dato ficticio",
                    new Periodicidad(1, UnidadPeriodicidad.SEMANAS, 2), hoy.minusWeeks(8),
                    ahora.minusWeeks(8), EstadoPrescripcion.FINALIZADA));
        }
    }
}

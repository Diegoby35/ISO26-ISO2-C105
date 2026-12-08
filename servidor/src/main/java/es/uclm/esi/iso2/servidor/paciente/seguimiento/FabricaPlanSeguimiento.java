package es.uclm.esi.iso2.servidor.paciente.seguimiento;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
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
 * Monta el servicio del CU10 con datos de ejemplo ficticios (D-08). Es el punto de entrada de los clientes
 * mientras la comunicación sea simulada (D-13).
 *
 * <p>El paciente de ejemplo es {@link #PACIENTE_EJEMPLO} (PAC-3, el mismo que el CU01, el CU05 y el CU07) y
 * tiene:</p>
 * <ul>
 *   <li>una revisión oncológica con TAC cada 6 meses, 4 revisiones: la primera fue hace 6 meses y la segunda es
 *       hoy, así que quedan 3 pendientes;</li>
 *   <li>un cribado con mamografía anual, sin fin fijado, que empieza dentro de 2 meses;</li>
 *   <li>un seguimiento de la vesícula con ecografía, ya finalizado (motivo OTRO con la explicación del médico).</li>
 * </ul>
 * <p>Además, PAC-1 tiene un seguimiento con radiografía, para probar que un paciente no ve el de otro.</p>
 */
public final class FabricaPlanSeguimiento {

    public static final String PACIENTE_EJEMPLO = "PAC-3";
    public static final String OTRO_PACIENTE_EJEMPLO = "PAC-1";
    /** Revisión oncológica con TAC, 4 revisiones semestrales, con la segunda hoy. */
    public static final String SEGUIMIENTO_ONCOLOGICO = "PSG-CU10-1";
    /** Cribado con mamografía anual, sin número de revisiones fijado. */
    public static final String SEGUIMIENTO_CRIBADO = "PSG-CU10-2";
    /** Seguimiento con ecografía ya finalizado. */
    public static final String SEGUIMIENTO_FINALIZADO = "PSG-CU10-3";
    /** Seguimiento de {@link #OTRO_PACIENTE_EJEMPLO}. */
    public static final String SEGUIMIENTO_DE_OTRO_PACIENTE = "PSG-CU10-4";

    private FabricaPlanSeguimiento() {
    }

    public static IPlanSeguimientoService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new PrescripcionSeguimientoRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), registroPacientesDeEjemplo(),
                Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe las prescripciones compartidas con el CU12 y el CU13, el catálogo (CU32) y el registro de
     * pacientes (CU23), para que el paciente vea al momento lo que le prescribe su médico. Solo añade los datos de
     * ejemplo que el repositorio no tenga.
     */
    public static IPlanSeguimientoService crearConDatosDeEjemplo(IPrescripcionSeguimientoRepository prescripciones,
                                                                 ICatalogoPruebas catalogo,
                                                                 IRegistroPacientes pacientes, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        guardarSiFalta(prescripciones, new PrescripcionSeguimiento(SEGUIMIENTO_ONCOLOGICO, PACIENTE_EJEMPLO, "MED-1",
                "TAC-ABD", MotivoSeguimiento.REVISION_ONCOLOGICA,
                "Control después de la intervención (dato ficticio)",
                new Periodicidad(6, UnidadPeriodicidad.MESES, 4), hoy.minusMonths(6), ahora.minusMonths(7),
                EstadoPrescripcion.ACTIVA));
        guardarSiFalta(prescripciones, new PrescripcionSeguimiento(SEGUIMIENTO_CRIBADO, PACIENTE_EJEMPLO, "MED-2",
                "MAMO", MotivoSeguimiento.CRIBADO, "", new Periodicidad(12, UnidadPeriodicidad.MESES, null),
                hoy.plusMonths(2), ahora.minusDays(10), EstadoPrescripcion.ACTIVA));
        guardarSiFalta(prescripciones, new PrescripcionSeguimiento(SEGUIMIENTO_FINALIZADO, PACIENTE_EJEMPLO, "MED-1",
                "ECO-ABD", MotivoSeguimiento.OTRO, "Control de la vesícula después del cólico (dato ficticio)",
                new Periodicidad(3, UnidadPeriodicidad.MESES, 2), hoy.minusMonths(12), ahora.minusMonths(13),
                EstadoPrescripcion.FINALIZADA));
        guardarSiFalta(prescripciones, new PrescripcionSeguimiento(SEGUIMIENTO_DE_OTRO_PACIENTE,
                OTRO_PACIENTE_EJEMPLO, "MED-1", "RX-TORAX", MotivoSeguimiento.CONTROL_NODULOS, "",
                new Periodicidad(3, UnidadPeriodicidad.MESES, 2), hoy.plusMonths(1), ahora.minusDays(3),
                EstadoPrescripcion.ACTIVA));
        return new PlanSeguimientoServiceImpl(new ControlAccesoPacienteRegistrado(pacientes), prescripciones, catalogo,
                reloj);
    }

    /** Los pacientes de ejemplo de los demás casos de uso (PAC-1 a PAC-3), cuando no se comparte el del CU23. */
    public static IRegistroPacientes registroPacientesDeEjemplo() {
        return new RegistroPacientesEnMemoria(Map.of(
                OTRO_PACIENTE_EJEMPLO, Set.of("MED-1"),
                "PAC-2", Set.of("MED-2"),
                PACIENTE_EJEMPLO, Set.of("MED-1", "MED-2")));
    }

    private static void guardarSiFalta(IPrescripcionSeguimientoRepository repositorio,
                                       PrescripcionSeguimiento prescripcion) {
        if (repositorio.buscarPorId(prescripcion.idPrescripcion()).isEmpty()) {
            repositorio.guardar(prescripcion);
        }
    }
}

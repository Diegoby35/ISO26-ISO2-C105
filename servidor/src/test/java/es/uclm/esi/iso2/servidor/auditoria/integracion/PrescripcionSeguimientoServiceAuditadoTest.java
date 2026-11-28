package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.seguimiento.DatosPrescripcion;
import es.uclm.esi.iso2.servidor.medico.seguimiento.IPrescripcionSeguimientoService;
import es.uclm.esi.iso2.servidor.medico.seguimiento.ResultadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

/** Tests del decorador que audita el CU12 (CU35, D-22, D-28), con un doble del servicio escrito a mano. */
@DisplayName("CU12 - Auditoría de las prescripciones de seguimiento")
class PrescripcionSeguimientoServiceAuditadoTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 14, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final TipoPrueba RX = new TipoPrueba("RX-TORAX", "Radiografía de tórax", Modalidad.RADIOGRAFIA,
            RequisitosPrueba.ninguno());

    private static ResultadoPrescripcion resultado(String id) {
        return new ResultadoPrescripcion(id, "PAC-1", "MED-1", "RX-TORAX", "Radiografía de tórax",
                MotivoSeguimiento.CRIBADO, "", new Periodicidad(1, UnidadPeriodicidad.MESES, null),
                LocalDate.of(2026, 12, 1), AHORA, EstadoPrescripcion.ACTIVA, List.of());
    }

    /** Doble del servicio: devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IPrescripcionSeguimientoService {
        Supplier<ResultadoPrescripcion> alPrescribir = () -> resultado("PSG-1");
        Supplier<List<ResultadoPrescripcion>> alConsultar = List::of;

        @Override
        public ResultadoPrescripcion prescribir(String idMedico, DatosPrescripcion datos) {
            return alPrescribir.get();
        }

        @Override
        public List<ResultadoPrescripcion> consultarPorPaciente(String idMedico, String idPaciente) {
            return alConsultar.get();
        }

        @Override
        public List<TipoPrueba> consultarCatalogo() {
            return List.of(RX);
        }
    }

    private final AccesoClinicoRepositoryEnMemoria accesos = new AccesoClinicoRepositoryEnMemoria();
    private final ServicioFalso servicio = new ServicioFalso();
    private final PrescripcionSeguimientoServiceAuditado auditado =
            new PrescripcionSeguimientoServiceAuditado(servicio, new AuditoriaClinica(accesos, RELOJ));

    private static DatosPrescripcion datos() {
        return new DatosPrescripcion("PAC-1", "RX-TORAX", MotivoSeguimiento.CRIBADO, null, 1,
                UnidadPeriodicidad.MESES, null, LocalDate.of(2026, 12, 1));
    }

    @Test
    @DisplayName("Prescribir queda como CREAR permitido de la prescripción")
    void prescribirPermitido() {
        // Ejecutar
        ResultadoPrescripcion r = auditado.prescribir("MED-1", datos());
        // Comprobar
        AccesoClinico traza = accesos.obtenerTodas().get(0);
        assertAll(
                () -> assertEquals("PSG-1", r.idPrescripcion()),
                () -> assertEquals("CU12", traza.casoDeUso()),
                () -> assertEquals("PAC-1", traza.idPaciente()),
                () -> assertEquals(TipoRecursoClinico.PRESCRIPCION_SEGUIMIENTO, traza.recurso()),
                () -> assertEquals("PSG-1", traza.idRecurso()),
                () -> assertEquals(OperacionClinica.CREAR, traza.operacion()),
                () -> assertEquals(ResultadoAcceso.PERMITIDO, traza.resultado()));
    }

    @Test
    @DisplayName("Prescribir rechazado por permisos queda DENEGADO y la excepción sigue su camino")
    void prescribirDenegado() {
        // Preparar
        SecurityException original = new SecurityException("no");
        servicio.alPrescribir = () -> {
            throw original;
        };
        // Ejecutar
        SecurityException e = assertThrows(SecurityException.class, () -> auditado.prescribir("ADMVO-1", datos()));
        // Comprobar
        AccesoClinico traza = accesos.obtenerTodas().get(0);
        assertAll(
                () -> assertSame(original, e),
                () -> assertTrue(traza.denegado()),
                () -> assertEquals("PAC-1", traza.idPaciente()),
                () -> assertNull(traza.idRecurso()));
    }

    @Test
    @DisplayName("Sin datos rechazado por permisos queda DENEGADO sin paciente")
    void prescribirDenegadoSinDatos() {
        // Preparar
        servicio.alPrescribir = () -> {
            throw new SecurityException("no");
        };
        // Ejecutar
        assertThrows(SecurityException.class, () -> auditado.prescribir(null, null));
        // Comprobar
        assertNull(accesos.obtenerTodas().get(0).idPaciente());
    }

    @Test
    @DisplayName("Un error de datos no se registra")
    void errorDeDatosNoSeRegistra() {
        // Preparar
        servicio.alPrescribir = () -> {
            throw new IllegalArgumentException("mal");
        };
        // Ejecutar
        assertThrows(IllegalArgumentException.class, () -> auditado.prescribir("MED-1", datos()));
        // Comprobar
        assertTrue(accesos.obtenerTodas().isEmpty());
    }

    @Test
    @DisplayName("Consultar deja un CONSULTAR por cada prescripción mostrada")
    void consultarPermitido() {
        // Preparar
        servicio.alConsultar = () -> List.of(resultado("PSG-1"), resultado("PSG-2"));
        // Ejecutar
        List<ResultadoPrescripcion> lista = auditado.consultarPorPaciente("MED-1", "PAC-1");
        // Comprobar
        assertAll(
                () -> assertEquals(2, lista.size()),
                () -> assertEquals(List.of("PSG-1", "PSG-2"),
                        accesos.obtenerTodas().stream().map(AccesoClinico::idRecurso).toList()),
                () -> assertTrue(accesos.obtenerTodas().stream()
                        .allMatch(a -> a.operacion() == OperacionClinica.CONSULTAR && !a.denegado())));
    }

    @Test
    @DisplayName("Consultar rechazado por permisos queda DENEGADO con el paciente pedido")
    void consultarDenegado() {
        // Preparar
        servicio.alConsultar = () -> {
            throw new SecurityException("no");
        };
        // Ejecutar
        assertThrows(SecurityException.class, () -> auditado.consultarPorPaciente("MED-1", "PAC-2"));
        // Comprobar
        AccesoClinico traza = accesos.obtenerTodas().get(0);
        assertAll(
                () -> assertTrue(traza.denegado()),
                () -> assertEquals("PAC-2", traza.idPaciente()),
                () -> assertEquals(OperacionClinica.CONSULTAR, traza.operacion()));
    }

    @Test
    @DisplayName("El catálogo se delega y no se audita")
    void catalogoNoSeAudita() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(List.of(RX), auditado.consultarCatalogo()),
                () -> assertTrue(accesos.obtenerTodas().isEmpty()));
    }
}

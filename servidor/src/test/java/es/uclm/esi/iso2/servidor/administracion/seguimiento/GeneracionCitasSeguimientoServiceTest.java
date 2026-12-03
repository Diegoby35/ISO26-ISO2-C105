package es.uclm.esi.iso2.servidor.administracion.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.necesidadcita.EstadoNecesidadCita;
import es.uclm.esi.iso2.servidor.necesidadcita.INecesidadCitaRepository;
import es.uclm.esi.iso2.servidor.necesidadcita.NecesidadCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.IPrescripcionSeguimientoRepository;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

@DisplayName("CU13 - Generación automática de citas de seguimiento (servidor)")
class GeneracionCitasSeguimientoServiceTest {

    private static final String ADMIN = "ADMVO-1";
    private static final Instant INSTANTE = Instant.parse("2026-11-30T10:00:00Z");
    private static final LocalDate HOY = LocalDate.of(2026, 11, 30);

    private IPrescripcionSeguimientoRepository prescripciones;
    private INecesidadCitaRepository necesidades;
    private GeneracionCitasSeguimientoServiceImpl servicio;

    @BeforeEach
    void setUp() {
        prescripciones = new PrescripcionSeguimientoRepositoryEnMemoria();
        necesidades = new NecesidadCitaRepositoryEnMemoria();
        servicio = servicioConReloj(Clock.fixed(INSTANTE, ZoneOffset.UTC));
    }

    private GeneracionCitasSeguimientoServiceImpl servicioConReloj(Clock reloj) {
        return new GeneracionCitasSeguimientoServiceImpl(
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)), prescripciones, necesidades,
                new RegistroPacientesEnMemoria(Map.of("PAC-1", Set.of("MED-1"))),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), reloj);
    }

    private PrescripcionSeguimiento prescripcion(String id, String paciente, String prueba, Periodicidad periodicidad,
                                                 LocalDate inicio, EstadoPrescripcion estado) {
        PrescripcionSeguimiento p = new PrescripcionSeguimiento(id, paciente, "MED-1", prueba,
                MotivoSeguimiento.CRIBADO, "", periodicidad, inicio, LocalDateTime.of(2026, 1, 1, 9, 0), estado);
        prescripciones.guardar(p);
        return p;
    }

    private Periodicidad mensual(Integer revisiones) {
        return new Periodicidad(1, UnidadPeriodicidad.MESES, revisiones);
    }

    @Nested
    @DisplayName("CA1 - genera necesidades pendientes cuando se cumple la periodicidad")
    class Generacion {

        @Test
        @DisplayName("VL: la revisión que vence hoy se genera y la de mañana no")
        void venceHoyYNoManana() {
            // Preparar
            prescripcion("P1", "PAC-1", "RX-TORAX", mensual(5), HOY.minusMonths(1), EstadoPrescripcion.ACTIVA);

            // Ejecutar
            ResultadoGeneracionSeguimiento r = servicio.generarNecesidadesVencidas();

            // Comprobar: revisiones 1 (hace un mes) y 2 (hoy); la 3 es dentro de un mes
            assertAll(
                    () -> assertEquals(2, r.nuevas().size()),
                    () -> assertEquals(HOY.minusMonths(1), r.nuevas().get(0).fechaPrevista()),
                    () -> assertEquals(HOY, r.nuevas().get(1).fechaPrevista()),
                    () -> assertEquals(1, r.prescripcionesEvaluadas()),
                    () -> assertEquals(0, r.prescripcionesOmitidas()));
        }

        @Test
        @DisplayName("VL: una prescripción que empieza mañana no genera nada")
        void empiezaManana() {
            prescripcion("P1", "PAC-1", "RX-TORAX", mensual(3), HOY.plusDays(1), EstadoPrescripcion.ACTIVA);

            ResultadoGeneracionSeguimiento r = servicio.generarNecesidadesVencidas();

            assertTrue(r.nuevas().isEmpty());
        }

        @Test
        @DisplayName("Cada necesidad es PENDIENTE y conserva prescripción, paciente, prueba y revisión (CA2)")
        void conservaOrigen() {
            prescripcion("P1", "PAC-1", "RX-TORAX", mensual(3), HOY, EstadoPrescripcion.ACTIVA);

            ResultadoNecesidadCita n = servicio.generarNecesidadesVencidas().nuevas().get(0);

            assertAll(
                    () -> assertEquals("P1-R1", n.idNecesidad()),
                    () -> assertEquals("P1", n.idPrescripcion()),
                    () -> assertEquals("PAC-1", n.idPaciente()),
                    () -> assertEquals("RX-TORAX", n.codigoTipoPrueba()),
                    () -> assertEquals(1, n.numeroRevision()),
                    () -> assertEquals(EstadoNecesidadCita.PENDIENTE, n.estado()),
                    () -> assertEquals(LocalDateTime.of(2026, 11, 30, 10, 0), n.fechaGeneracion()));
        }

        @Test
        @DisplayName("No genera más revisiones que las fijadas por la periodicidad")
        void respetaElNumeroDeRevisiones() {
            prescripcion("P1", "PAC-1", "RX-TORAX", new Periodicidad(1, UnidadPeriodicidad.SEMANAS, 2),
                    HOY.minusWeeks(10), EstadoPrescripcion.ACTIVA);

            assertEquals(2, servicio.generarNecesidadesVencidas().nuevas().size());
        }

        @Test
        @DisplayName("Un seguimiento indefinido genera hasta hoy")
        void indefinido() {
            prescripcion("P1", "PAC-1", "RX-TORAX", new Periodicidad(2, UnidadPeriodicidad.SEMANAS, null),
                    HOY.minusWeeks(4), EstadoPrescripcion.ACTIVA);

            // Revisiones en -4, -2 y 0 semanas
            assertEquals(3, servicio.generarNecesidadesVencidas().nuevas().size());
        }
    }

    @Nested
    @DisplayName("Sin duplicados para el mismo periodo")
    class SinDuplicados {

        @Test
        @DisplayName("Ejecutar dos veces el mismo día no repite las necesidades")
        void dosEjecuciones() {
            prescripcion("P1", "PAC-1", "RX-TORAX", mensual(3), HOY.minusMonths(1), EstadoPrescripcion.ACTIVA);

            ResultadoGeneracionSeguimiento primera = servicio.generarNecesidadesVencidas();
            ResultadoGeneracionSeguimiento segunda = servicio.generarNecesidadesVencidas();

            assertAll(
                    () -> assertEquals(2, primera.nuevas().size()),
                    () -> assertTrue(segunda.nuevas().isEmpty()),
                    () -> assertEquals(2, necesidades.buscarPorPrescripcion("P1").size()));
        }

        @Test
        @DisplayName("Al vencer la siguiente revisión solo se genera esa")
        void soloLaNueva() {
            prescripcion("P1", "PAC-1", "RX-TORAX", mensual(3), HOY, EstadoPrescripcion.ACTIVA);
            servicio.generarNecesidadesVencidas();

            ResultadoGeneracionSeguimiento r = servicioConReloj(
                    Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)).generarNecesidadesVencidas();

            assertAll(
                    () -> assertEquals(1, r.nuevas().size()),
                    () -> assertEquals("P1-R2", r.nuevas().get(0).idNecesidad()));
        }
    }

    @Nested
    @DisplayName("CA4 - solo prescripciones válidas y activas")
    class Validas {

        @Test
        @DisplayName("Una prescripción finalizada no genera nada ni se evalúa")
        void finalizada() {
            prescripcion("P1", "PAC-1", "RX-TORAX", mensual(3), HOY.minusMonths(2), EstadoPrescripcion.FINALIZADA);

            ResultadoGeneracionSeguimiento r = servicio.generarNecesidadesVencidas();

            assertAll(
                    () -> assertEquals(0, r.prescripcionesEvaluadas()),
                    () -> assertTrue(r.nuevas().isEmpty()));
        }

        @Test
        @DisplayName("ERR: un paciente que ya no existe se omite")
        void pacienteInexistente() {
            prescripcion("P1", "PAC-X", "RX-TORAX", mensual(3), HOY, EstadoPrescripcion.ACTIVA);

            ResultadoGeneracionSeguimiento r = servicio.generarNecesidadesVencidas();

            assertAll(
                    () -> assertEquals(1, r.prescripcionesOmitidas()),
                    () -> assertTrue(r.nuevas().isEmpty()));
        }

        @Test
        @DisplayName("ERR: un tipo de prueba que ya no está en el catálogo se omite")
        void pruebaInexistente() {
            prescripcion("P1", "PAC-1", "NO-EXISTE", mensual(3), HOY, EstadoPrescripcion.ACTIVA);

            ResultadoGeneracionSeguimiento r = servicio.generarNecesidadesVencidas();

            assertAll(
                    () -> assertEquals(1, r.prescripcionesOmitidas()),
                    () -> assertTrue(r.nuevas().isEmpty()));
        }

        @Test
        @DisplayName("Una prescripción inválida no impide generar las de las demás")
        void noBloqueaLasDemas() {
            prescripcion("P1", "PAC-X", "RX-TORAX", mensual(3), HOY, EstadoPrescripcion.ACTIVA);
            prescripcion("P2", "PAC-1", "RX-TORAX", mensual(3), HOY, EstadoPrescripcion.ACTIVA);

            ResultadoGeneracionSeguimiento r = servicio.generarNecesidadesVencidas();

            assertAll(
                    () -> assertEquals(1, r.nuevas().size()),
                    () -> assertEquals("P2-R1", r.nuevas().get(0).idNecesidad()));
        }
    }

    @Nested
    @DisplayName("CA3 - preparadas para su asignación por el personal")
    class Consulta {

        @Test
        @DisplayName("El administrativo ve las pendientes ordenadas por fecha prevista")
        void pendientesOrdenadas() {
            prescripcion("P1", "PAC-1", "RX-TORAX", mensual(3), HOY.minusMonths(2), EstadoPrescripcion.ACTIVA);
            servicio.generarAhora(ADMIN);

            ResultadoNecesidadesCita r = servicio.consultarPendientes(ADMIN);

            assertAll(
                    () -> assertEquals(3, r.necesidades().size()),
                    () -> assertEquals(HOY.minusMonths(2), r.necesidades().get(0).fechaPrevista()),
                    () -> assertEquals(HOY, r.necesidades().get(2).fechaPrevista()));
        }

        @Test
        @DisplayName("Una necesidad asignada ya no aparece como pendiente")
        void asignadaNoApareceEnPendientes() {
            prescripcion("P1", "PAC-1", "RX-TORAX", mensual(3), HOY, EstadoPrescripcion.ACTIVA);
            servicio.generarNecesidadesVencidas();
            necesidades.actualizar(necesidades.buscarPorId("P1-R1").orElseThrow()
                    .conEstado(EstadoNecesidadCita.ASIGNADA));

            assertTrue(servicio.consultarPendientes(ADMIN).necesidades().isEmpty());
        }

        @Test
        @DisplayName("ERR: quien no es administrativo no puede consultar ni lanzar la generación")
        void sinPermisos() {
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarPendientes("MED-1")),
                    () -> assertThrows(SecurityException.class, () -> servicio.generarAhora("MED-1")),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarPendientes(null)));
        }
    }

    @Test
    @DisplayName("ERR: el constructor rechaza dependencias nulas")
    void constructorConNulos() {
        Clock reloj = Clock.fixed(INSTANTE, ZoneOffset.UTC);
        assertThrows(NullPointerException.class, () -> new GeneracionCitasSeguimientoServiceImpl(
                null, prescripciones, necesidades, new RegistroPacientesEnMemoria(Map.of()),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), reloj));
    }
}

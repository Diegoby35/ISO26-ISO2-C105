package es.uclm.esi.iso2.servidor.paciente.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.IPrescripcionSeguimientoRepository;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

@DisplayName("CU10 - Acceso a información sobre pruebas de seguimiento y revisiones periódicas")
class PlanSeguimientoServiceTest {

    private static final String PACIENTE = "PAC-1";
    private static final String OTRO_PACIENTE = "PAC-2";
    private static final String SIN_SEGUIMIENTO = "PAC-3";
    private static final LocalDate HOY = LocalDate.of(2026, 12, 9);
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-09T09:00:00Z"), ZoneOffset.UTC);

    private final PrescripcionSeguimientoRepositoryEnMemoria prescripciones = new PrescripcionSeguimientoRepositoryEnMemoria();
    private final IPlanSeguimientoService servicio = servicioSobre(prescripciones);

    private static IPlanSeguimientoService servicioSobre(IPrescripcionSeguimientoRepository repositorio) {
        return new PlanSeguimientoServiceImpl(new ControlAccesoPacienteRegistrado(new RegistroPacientesEnMemoria(Map.of(
                PACIENTE, Set.of("MED-1"), OTRO_PACIENTE, Set.of("MED-1"), SIN_SEGUIMIENTO, Set.of("MED-1")))),
                repositorio, CatalogoPruebasEnMemoria.conDatosDeEjemplo(), RELOJ);
    }

    private static PrescripcionSeguimiento prescripcion(String id, String idPaciente, String tipo,
                                                        Periodicidad periodicidad, LocalDate inicio,
                                                        EstadoPrescripcion estado, LocalDateTime registrada) {
        return new PrescripcionSeguimiento(id, idPaciente, "MED-1", tipo, MotivoSeguimiento.CONTROL_NODULOS,
                "Nódulo de 6 mm", periodicidad, inicio, registrada, estado);
    }

    private PrescripcionSeguimiento activa(String id, Periodicidad periodicidad, LocalDate inicio) {
        PrescripcionSeguimiento p = prescripcion(id, PACIENTE, "RX-TORAX", periodicidad, inicio,
                EstadoPrescripcion.ACTIVA, HOY.minusDays(1).atStartOfDay());
        prescripciones.guardar(p);
        return p;
    }

    private ResultadoSeguimiento unico() {
        List<ResultadoSeguimiento> seguimientos = servicio.consultarPlan(PACIENTE).seguimientos();
        assertEquals(1, seguimientos.size());
        return seguimientos.get(0);
    }

    private static List<LocalDate> fechas(ResultadoSeguimiento seguimiento) {
        return seguimiento.proximasRevisiones().stream().map(RevisionPrevista::fechaEstimada).toList();
    }

    private static List<Integer> numeros(ResultadoSeguimiento seguimiento) {
        return seguimiento.proximasRevisiones().stream().map(RevisionPrevista::numero).toList();
    }

    @Nested
    @DisplayName("CA1 - El paciente accede a la información de sus pruebas de seguimiento")
    class Acceso {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"  ", "PAC-99", "MED-1"})
        @DisplayName("ERR: un usuario que no es paciente no ve ningún plan (SecurityException)")
        void noPaciente(String usuario) {
            // Preparar
            activa("PSG-1", new Periodicidad(6, UnidadPeriodicidad.MESES, 4), HOY);
            // Ejecutar
            SecurityException e = assertThrows(SecurityException.class, () -> servicio.consultarPlan(usuario));
            // Comprobar
            assertEquals("Solo un paciente identificado puede consultar su plan de seguimiento.", e.getMessage());
        }

        @Test
        @DisplayName("CE: el paciente solo ve sus seguimientos, no los de otro paciente")
        void soloLosSuyos() {
            // Preparar
            activa("PSG-1", new Periodicidad(6, UnidadPeriodicidad.MESES, 4), HOY);
            prescripciones.guardar(prescripcion("PSG-2", OTRO_PACIENTE, "MAMO",
                    new Periodicidad(12, UnidadPeriodicidad.MESES, null), HOY, EstadoPrescripcion.ACTIVA,
                    HOY.atStartOfDay()));
            // Ejecutar
            ResultadoPlanSeguimiento plan = servicio.consultarPlan(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(PACIENTE, plan.idPaciente()),
                    () -> assertEquals(List.of("PSG-1"),
                            plan.seguimientos().stream().map(ResultadoSeguimiento::idPrescripcion).toList()));
        }

        @Test
        @DisplayName("VL: un paciente sin seguimientos recibe un plan vacío, no un error")
        void sinSeguimientos() {
            // Ejecutar
            ResultadoPlanSeguimiento plan = servicio.consultarPlan(SIN_SEGUIMIENTO);
            // Comprobar
            assertTrue(plan.seguimientos().isEmpty());
        }

        @Test
        @DisplayName("CE: la consulta solo lee: no guarda ni cambia la prescripción")
        void soloLectura() {
            // Preparar: repositorio que falla si alguien intenta guardar
            PrescripcionSeguimiento original = prescripcion("PSG-1", PACIENTE, "RX-TORAX",
                    new Periodicidad(6, UnidadPeriodicidad.MESES, 4), HOY, EstadoPrescripcion.ACTIVA,
                    HOY.atStartOfDay());
            IPrescripcionSeguimientoRepository soloLectura = new IPrescripcionSeguimientoRepository() {
                @Override
                public void guardar(PrescripcionSeguimiento prescripcion) {
                    throw new AssertionError("La consulta del CU10 no debe guardar prescripciones");
                }

                @Override
                public Optional<PrescripcionSeguimiento> buscarPorId(String idPrescripcion) {
                    return Optional.of(original).filter(p -> p.idPrescripcion().equals(idPrescripcion));
                }

                @Override
                public List<PrescripcionSeguimiento> buscarPorPaciente(String idPaciente) {
                    return PACIENTE.equals(idPaciente) ? List.of(original) : List.of();
                }

                @Override
                public List<PrescripcionSeguimiento> buscarActivas() {
                    return List.of(original);
                }
            };
            // Ejecutar
            ResultadoPlanSeguimiento plan = servicioSobre(soloLectura).consultarPlan(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(1, plan.seguimientos().size()),
                    () -> assertEquals(EstadoPrescripcion.ACTIVA, soloLectura.buscarPorId("PSG-1").orElseThrow().estado()),
                    () -> assertThrows(UnsupportedOperationException.class,
                            () -> plan.seguimientos().get(0).proximasRevisiones().clear()));
        }
    }

    @Nested
    @DisplayName("CA2 - Frecuencia, objetivo, indicaciones y fecha estimada de cada revisión")
    class Informacion {

        @Test
        @DisplayName("CE: se devuelven el objetivo, la explicación, la frecuencia, la prueba y su inicio")
        void datosDelSeguimiento() {
            // Preparar
            Periodicidad semestral = new Periodicidad(6, UnidadPeriodicidad.MESES, 4);
            activa("PSG-1", semestral, HOY.plusDays(10));
            // Ejecutar
            ResultadoSeguimiento seguimiento = unico();
            // Comprobar
            assertAll(
                    () -> assertEquals("Radiografía de tórax", seguimiento.nombrePrueba()),
                    () -> assertEquals("RADIOGRAFIA", seguimiento.modalidad()),
                    () -> assertEquals(MotivoSeguimiento.CONTROL_NODULOS, seguimiento.objetivo()),
                    () -> assertEquals("Nódulo de 6 mm", seguimiento.explicacion()),
                    () -> assertEquals(semestral, seguimiento.periodicidad()),
                    () -> assertEquals(HOY.plusDays(10), seguimiento.fechaInicio()),
                    () -> assertTrue(seguimiento.activo()));
        }

        @Test
        @DisplayName("CE: con revisiones fijadas se estiman todas las pendientes, numeradas en el seguimiento")
        void todasLasPendientes() {
            // Preparar: 4 revisiones semestrales que empezaron hace 5 meses (la 1.ª ya pasó)
            activa("PSG-1", new Periodicidad(6, UnidadPeriodicidad.MESES, 4), HOY.minusMonths(5));
            // Ejecutar
            ResultadoSeguimiento seguimiento = unico();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(2, 3, 4), numeros(seguimiento)),
                    () -> assertEquals(List.of(HOY.plusMonths(1), HOY.plusMonths(7), HOY.plusMonths(13)),
                            fechas(seguimiento)));
        }

        @Test
        @DisplayName("VL: una revisión que cae hoy está pendiente; una de ayer, no")
        void revisionDeHoyYDeAyer() {
            // Preparar
            activa("PSG-HOY", new Periodicidad(2, UnidadPeriodicidad.SEMANAS, 2), HOY.minusWeeks(2));
            prescripciones.guardar(prescripcion("PSG-AYER", OTRO_PACIENTE, "RX-TORAX",
                    new Periodicidad(2, UnidadPeriodicidad.SEMANAS, 2), HOY.minusWeeks(2).minusDays(1),
                    EstadoPrescripcion.ACTIVA, HOY.atStartOfDay()));
            // Ejecutar
            ResultadoSeguimiento hoy = unico();
            ResultadoSeguimiento ayer = servicio.consultarPlan(OTRO_PACIENTE).seguimientos().get(0);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(new RevisionPrevista(2, HOY)), hoy.proximasRevisiones()),
                    () -> assertTrue(ayer.proximasRevisiones().isEmpty()));
        }

        @Test
        @DisplayName("VL: sin número de revisiones se estiman solo las próximas " + PlanSeguimientoServiceImpl.PROXIMAS_REVISIONES_SIN_FIN)
        void indefinido() {
            // Preparar: anual que empezó hace 3 años y 1 día (ya van 4 revisiones pasadas)
            activa("PSG-1", new Periodicidad(12, UnidadPeriodicidad.MESES, null), HOY.minusYears(3).minusDays(1));
            // Ejecutar
            ResultadoSeguimiento seguimiento = unico();
            // Comprobar
            assertAll(
                    () -> assertEquals(PlanSeguimientoServiceImpl.PROXIMAS_REVISIONES_SIN_FIN,
                            seguimiento.proximasRevisiones().size()),
                    () -> assertEquals(5, seguimiento.proximasRevisiones().get(0).numero()),
                    () -> assertEquals(HOY.plusYears(1).minusDays(1), seguimiento.proximasRevisiones().get(0).fechaEstimada()),
                    () -> assertTrue(seguimiento.periodicidad().esIndefinida()));
        }

        @Test
        @DisplayName("VL: un seguimiento activo con todas sus revisiones pasadas no tiene revisiones pendientes")
        void todasPasadas() {
            // Preparar: 2 revisiones mensuales, la última fue hace un mes
            activa("PSG-1", new Periodicidad(1, UnidadPeriodicidad.MESES, 2), HOY.minusMonths(2));
            // Ejecutar y comprobar
            assertTrue(unico().proximasRevisiones().isEmpty());
        }

        @Test
        @DisplayName("CE: un seguimiento finalizado se muestra, pero sin revisiones pendientes")
        void finalizado() {
            // Preparar
            prescripciones.guardar(prescripcion("PSG-1", PACIENTE, "RX-TORAX",
                    new Periodicidad(1, UnidadPeriodicidad.MESES, null), HOY.minusMonths(2),
                    EstadoPrescripcion.FINALIZADA, HOY.minusMonths(3).atStartOfDay()));
            // Ejecutar
            ResultadoSeguimiento seguimiento = unico();
            // Comprobar
            assertAll(
                    () -> assertFalse(seguimiento.activo()),
                    () -> assertTrue(seguimiento.proximasRevisiones().isEmpty()));
        }

        @Test
        @DisplayName("CE: las indicaciones salen del catálogo: preparación, contraste, consentimiento y seguridad")
        void indicacionesDelCatalogo() {
            // Preparar: el TAC abdominal del catálogo tiene todos los requisitos
            prescripciones.guardar(prescripcion("PSG-1", PACIENTE, "TAC-ABD",
                    new Periodicidad(6, UnidadPeriodicidad.MESES, 2), HOY, EstadoPrescripcion.ACTIVA,
                    HOY.atStartOfDay()));
            // Ejecutar
            List<String> indicaciones = unico().indicaciones();
            // Comprobar
            assertAll(
                    () -> assertEquals(4, indicaciones.size()),
                    () -> assertEquals("Ayuno de 6 horas", indicaciones.get(0)),
                    () -> assertEquals(PlanSeguimientoServiceImpl.CON_CONTRASTE, indicaciones.get(1)),
                    () -> assertEquals(PlanSeguimientoServiceImpl.CON_CONSENTIMIENTO, indicaciones.get(2)));
        }

        @Test
        @DisplayName("VL: una prueba sin requisitos no tiene indicaciones")
        void sinIndicaciones() {
            // Preparar
            assertTrue(PlanSeguimientoServiceImpl.indicaciones(RequisitosPrueba.ninguno()).isEmpty());
            prescripciones.guardar(prescripcion("PSG-1", PACIENTE, "MAMO",
                    new Periodicidad(12, UnidadPeriodicidad.MESES, null), HOY, EstadoPrescripcion.ACTIVA,
                    HOY.atStartOfDay()));
            // Ejecutar y comprobar
            assertTrue(unico().indicaciones().isEmpty());
        }

        @Test
        @DisplayName("ERR: un tipo de prueba que ya no está en el catálogo se muestra sin fallar")
        void tipoFueraDelCatalogo() {
            // Preparar
            prescripciones.guardar(new PrescripcionSeguimiento("PSG-1", PACIENTE, "MED-1", "BORRADO",
                    MotivoSeguimiento.CRIBADO, null, new Periodicidad(1, UnidadPeriodicidad.MESES, 1), HOY,
                    HOY.atStartOfDay(), EstadoPrescripcion.ACTIVA));
            // Ejecutar
            ResultadoSeguimiento seguimiento = unico();
            // Comprobar
            assertAll(
                    () -> assertEquals(PlanSeguimientoServiceImpl.PRUEBA_SIN_TIPO, seguimiento.nombrePrueba()),
                    () -> assertNull(seguimiento.modalidad()),
                    () -> assertTrue(seguimiento.indicaciones().isEmpty()),
                    () -> assertEquals("", seguimiento.explicacion()),
                    () -> assertEquals(List.of(new RevisionPrevista(1, HOY)), seguimiento.proximasRevisiones()));
        }
    }

    @Nested
    @DisplayName("CA3 - Apartado propio del plan de seguimiento, ordenado")
    class Orden {

        @Test
        @DisplayName("CE: primero los activos y, dentro de cada grupo, el más reciente primero")
        void activosPrimero() {
            // Preparar
            Periodicidad mensual = new Periodicidad(1, UnidadPeriodicidad.MESES, 3);
            prescripciones.guardar(prescripcion("PSG-FIN", PACIENTE, "RX-TORAX", mensual, HOY,
                    EstadoPrescripcion.FINALIZADA, HOY.atStartOfDay()));
            prescripciones.guardar(prescripcion("PSG-ANTIGUA", PACIENTE, "RX-TORAX", mensual, HOY,
                    EstadoPrescripcion.ACTIVA, HOY.minusMonths(2).atStartOfDay()));
            prescripciones.guardar(prescripcion("PSG-B", PACIENTE, "RX-TORAX", mensual, HOY,
                    EstadoPrescripcion.ACTIVA, HOY.minusDays(1).atStartOfDay()));
            prescripciones.guardar(prescripcion("PSG-A", PACIENTE, "RX-TORAX", mensual, HOY,
                    EstadoPrescripcion.ACTIVA, HOY.minusDays(1).atStartOfDay()));
            // Ejecutar
            List<String> orden = servicio.consultarPlan(PACIENTE).seguimientos().stream()
                    .map(ResultadoSeguimiento::idPrescripcion).toList();
            // Comprobar
            assertEquals(List.of("PSG-A", "PSG-B", "PSG-ANTIGUA", "PSG-FIN"), orden);
        }
    }

    @Nested
    @DisplayName("Contrato y DTO")
    class Contrato {

        @Test
        @DisplayName("ERR: el servicio exige todas sus dependencias")
        void dependencias() {
            // Preparar
            ControlAccesoPacienteRegistrado acceso = new ControlAccesoPacienteRegistrado(
                    new RegistroPacientesEnMemoria(Map.of()));
            CatalogoPruebasEnMemoria catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("El control de acceso es obligatorio", assertThrows(NullPointerException.class,
                            () -> new PlanSeguimientoServiceImpl(null, prescripciones, catalogo, RELOJ)).getMessage()),
                    () -> assertEquals("El repositorio de prescripciones es obligatorio",
                            assertThrows(NullPointerException.class,
                                    () -> new PlanSeguimientoServiceImpl(acceso, null, catalogo, RELOJ)).getMessage()),
                    () -> assertEquals("El catálogo de pruebas es obligatorio", assertThrows(NullPointerException.class,
                            () -> new PlanSeguimientoServiceImpl(acceso, prescripciones, null, RELOJ)).getMessage()),
                    () -> assertEquals("El reloj es obligatorio", assertThrows(NullPointerException.class,
                            () -> new PlanSeguimientoServiceImpl(acceso, prescripciones, catalogo, null)).getMessage()));
        }

        @Test
        @DisplayName("VL: una revisión empieza en el número 1 y necesita fecha")
        void revisionPrevista() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("El número de la revisión empieza en 1.", assertThrows(
                            IllegalArgumentException.class, () -> new RevisionPrevista(0, HOY)).getMessage()),
                    () -> assertEquals("La fecha estimada es obligatoria", assertThrows(NullPointerException.class,
                            () -> new RevisionPrevista(1, null)).getMessage()),
                    () -> assertEquals(1, new RevisionPrevista(1, HOY).numero()));
        }

        @Test
        @DisplayName("ERR: el plan y cada seguimiento exigen su identificador")
        void identificadores() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("El paciente es obligatorio", assertThrows(NullPointerException.class,
                            () -> new ResultadoPlanSeguimiento(null, List.of())).getMessage()),
                    () -> assertEquals("La prescripción es obligatoria", assertThrows(NullPointerException.class,
                            () -> new ResultadoSeguimiento(null, "X", null, MotivoSeguimiento.CRIBADO, "", null, HOY,
                                    EstadoPrescripcion.ACTIVA, List.of(), List.of())).getMessage()));
        }
    }
}

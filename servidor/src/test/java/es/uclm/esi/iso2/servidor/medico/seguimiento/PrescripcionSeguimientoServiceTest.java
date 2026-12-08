package es.uclm.esi.iso2.servidor.medico.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

/**
 * Tests unitarios del CU12 - Prescripción de pruebas de seguimiento (issues #49 y #100). Solo JUnit
 * Jupiter, con dobles escritos a mano. Los casos se agrupan por criterio de aceptación y salen de las
 * clases de equivalencia (CE), los valores límite (VL) y la conjetura de errores (ERR).
 */
@DisplayName("CU12 - Prescripción de pruebas de seguimiento")
class PrescripcionSeguimientoServiceTest {

    // ---------- Datos de prueba (ficticios, D-08) ----------
    private static final String MEDICO = "MED-1";
    private static final String OTRO_MEDICO = "MED-2";
    private static final String NO_MEDICO = "ADMVO-1";
    private static final String PACIENTE = "PAC-1";
    private static final String PACIENTE_DE_OTRO = "PAC-2";
    private static final String PACIENTE_INEXISTENTE = "PAC-99";

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 14, 10, 0);
    private static final LocalDate HOY = AHORA.toLocalDate();
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private static final TipoPrueba RX_TORAX = new TipoPrueba(
            "RX-TORAX", "Radiografía de tórax", Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno());
    private static final TipoPrueba MAMO = new TipoPrueba(
            "MAMO", "Mamografía", Modalidad.MAMOGRAFIA, RequisitosPrueba.ninguno());

    // ---------- Dobles de prueba escritos a mano ----------

    /** Fake: pacientes existentes y el médico que tiene a cargo a cada uno. */
    private static final class RegistroPacientesFalso implements IRegistroPacientes {
        private final Map<String, String> medicoDePaciente = Map.of(PACIENTE, MEDICO, PACIENTE_DE_OTRO, OTRO_MEDICO);

        @Override
        public boolean existePaciente(String idPaciente) {
            return idPaciente != null && medicoDePaciente.containsKey(idPaciente);
        }

        @Override
        public boolean esPacienteDelMedico(String idPaciente, String idMedico) {
            return idMedico.equals(medicoDePaciente.get(idPaciente));
        }
    }

    /** Espía: repositorio en memoria real que además cuenta las veces que se guarda. */
    private static final class RepositorioEspia extends PrescripcionSeguimientoRepositoryEnMemoria {
        int vecesGuardado;

        @Override
        public void guardar(PrescripcionSeguimiento prescripcion) {
            vecesGuardado++;
            super.guardar(prescripcion);
        }
    }

    private final RepositorioEspia repositorio = new RepositorioEspia();
    private final PrescripcionSeguimientoServiceImpl servicio = new PrescripcionSeguimientoServiceImpl(
            id -> MEDICO.equals(id) || OTRO_MEDICO.equals(id),
            new RegistroPacientesFalso(),
            new CatalogoPruebasEnMemoria(List.of(RX_TORAX, MAMO)),
            repositorio,
            RELOJ);

    private static DatosPrescripcion datosValidos() {
        return new DatosPrescripcion(PACIENTE, "RX-TORAX", MotivoSeguimiento.CONTROL_NODULOS,
                "  Nódulo de 6 mm  ", 6, UnidadPeriodicidad.MESES, 4, HOY.plusMonths(1));
    }

    private static DatosPrescripcion conFechaInicio(LocalDate fecha) {
        DatosPrescripcion d = datosValidos();
        return new DatosPrescripcion(d.idPaciente(), d.codigoTipoPrueba(), d.motivo(), d.observaciones(),
                d.intervalo(), d.unidad(), d.numeroRevisiones(), fecha);
    }

    private static DatosPrescripcion conPeriodicidad(Integer intervalo, UnidadPeriodicidad unidad, Integer revisiones) {
        DatosPrescripcion d = datosValidos();
        return new DatosPrescripcion(d.idPaciente(), d.codigoTipoPrueba(), d.motivo(), d.observaciones(),
                intervalo, unidad, revisiones, d.fechaInicio());
    }

    private static DatosPrescripcion conMotivo(MotivoSeguimiento motivo, String observaciones) {
        DatosPrescripcion d = datosValidos();
        return new DatosPrescripcion(d.idPaciente(), d.codigoTipoPrueba(), motivo, observaciones,
                d.intervalo(), d.unidad(), d.numeroRevisiones(), d.fechaInicio());
    }

    @Nested
    @DisplayName("CA1 - Un médico autorizado prescribe una prueba de seguimiento con su periodicidad")
    class Ca1Prescribir {

        @Test
        @DisplayName("CE válida: devuelve la prescripción ACTIVA con la periodicidad indicada")
        void prescripcionValida() {
            // Ejecutar
            ResultadoPrescripcion resultado = servicio.prescribir(MEDICO, datosValidos());
            // Comprobar
            assertAll(
                    () -> assertTrue(resultado.idPrescripcion().startsWith("PSG-")),
                    () -> assertEquals(EstadoPrescripcion.ACTIVA, resultado.estado()),
                    () -> assertEquals(new Periodicidad(6, UnidadPeriodicidad.MESES, 4), resultado.periodicidad()),
                    () -> assertEquals(MotivoSeguimiento.CONTROL_NODULOS, resultado.motivo()),
                    () -> assertEquals("Nódulo de 6 mm", resultado.observaciones()),
                    () -> assertEquals("Radiografía de tórax", resultado.nombreTipoPrueba()),
                    () -> assertEquals(AHORA, resultado.fechaPrescripcion()));
        }

        @ParameterizedTest(name = "CE: periodicidad en {0}")
        @EnumSource(UnidadPeriodicidad.class)
        void cualquierUnidad(UnidadPeriodicidad unidad) {
            // Ejecutar
            ResultadoPrescripcion resultado = servicio.prescribir(MEDICO, conPeriodicidad(1, unidad, null));
            // Comprobar
            assertEquals(unidad, resultado.periodicidad().unidad());
        }

        @ParameterizedTest(name = "CE: motivo {0}")
        @EnumSource(MotivoSeguimiento.class)
        void cualquierMotivoConObservaciones(MotivoSeguimiento motivo) {
            // Ejecutar
            ResultadoPrescripcion resultado = servicio.prescribir(MEDICO, conMotivo(motivo, "Explicación"));
            // Comprobar
            assertEquals(motivo, resultado.motivo());
        }

        @Test
        @DisplayName("CE: sin observaciones (motivo distinto de OTRO) se guardan vacías")
        void sinObservaciones() {
            // Ejecutar
            ResultadoPrescripcion resultado = servicio.prescribir(MEDICO, conMotivo(MotivoSeguimiento.CRIBADO, null));
            // Comprobar
            assertEquals("", resultado.observaciones());
        }

        @Test
        @DisplayName("VL: la primera revisión puede ser hoy")
        void inicioHoy() {
            // Ejecutar
            ResultadoPrescripcion resultado = servicio.prescribir(MEDICO, conFechaInicio(HOY));
            // Comprobar
            assertEquals(HOY, resultado.fechaInicio());
        }

        @Test
        @DisplayName("Dos prescripciones reciben identificadores distintos")
        void identificadoresDistintos() {
            // Ejecutar
            String primera = servicio.prescribir(MEDICO, datosValidos()).idPrescripcion();
            String segunda = servicio.prescribir(MEDICO, datosValidos()).idPrescripcion();
            // Comprobar
            assertNotEquals(primera, segunda);
        }

        @Test
        @DisplayName("El catálogo para el formulario es el del servidor")
        void catalogo() {
            // Ejecutar y comprobar
            assertEquals(List.of(RX_TORAX, MAMO), servicio.consultarCatalogo());
        }
    }

    @Nested
    @DisplayName("Validación de los datos de la prescripción")
    class Datos {

        @Test
        @DisplayName("ERR: sin datos")
        void sinDatos() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.prescribir(MEDICO, null));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @ParameterizedTest(name = "ERR: paciente \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void sinPaciente(String paciente) {
            // Preparar
            DatosPrescripcion d = datosValidos();
            DatosPrescripcion datos = new DatosPrescripcion(paciente, d.codigoTipoPrueba(), d.motivo(), d.observaciones(),
                    d.intervalo(), d.unidad(), d.numeroRevisiones(), d.fechaInicio());
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.prescribir(MEDICO, datos));
        }

        @ParameterizedTest(name = "ERR: tipo de prueba \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void sinTipo(String tipo) {
            // Preparar
            DatosPrescripcion d = datosValidos();
            DatosPrescripcion datos = new DatosPrescripcion(d.idPaciente(), tipo, d.motivo(), d.observaciones(),
                    d.intervalo(), d.unidad(), d.numeroRevisiones(), d.fechaInicio());
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.prescribir(MEDICO, datos));
        }

        @Test
        @DisplayName("CE no válida: tipo de prueba fuera del catálogo")
        void tipoFueraDeCatalogo() {
            // Preparar
            DatosPrescripcion d = datosValidos();
            DatosPrescripcion datos = new DatosPrescripcion(d.idPaciente(), "NO-EXISTE", d.motivo(), d.observaciones(),
                    d.intervalo(), d.unidad(), d.numeroRevisiones(), d.fechaInicio());
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.prescribir(MEDICO, datos));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @Test
        @DisplayName("ERR: sin motivo")
        void sinMotivo() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.prescribir(MEDICO, conMotivo(null, "Algo")));
        }

        @ParameterizedTest(name = "ERR: motivo OTRO con observaciones \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void otroSinObservaciones(String observaciones) {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.prescribir(MEDICO, conMotivo(MotivoSeguimiento.OTRO, observaciones)));
        }

        @Test
        @DisplayName("VL: observaciones de 1000 caracteres se aceptan y de 1001 no")
        void limiteObservaciones() {
            // Preparar
            String limite = "a".repeat(PrescripcionSeguimientoServiceImpl.MAX_OBSERVACIONES);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(limite, servicio.prescribir(MEDICO,
                            conMotivo(MotivoSeguimiento.CRIBADO, limite)).observaciones()),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.prescribir(MEDICO,
                            conMotivo(MotivoSeguimiento.CRIBADO, limite + "a"))));
        }

        @Test
        @DisplayName("ERR: sin intervalo")
        void sinIntervalo() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.prescribir(MEDICO, conPeriodicidad(null, UnidadPeriodicidad.MESES, null)));
        }

        @ParameterizedTest(name = "VL: intervalo {0} no válido")
        @ValueSource(ints = {0, 61})
        void intervaloFueraDeRango(int intervalo) {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.prescribir(MEDICO, conPeriodicidad(intervalo, UnidadPeriodicidad.MESES, null)));
        }

        @Test
        @DisplayName("ERR: sin unidad de periodicidad")
        void sinUnidad() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.prescribir(MEDICO, conPeriodicidad(3, null, null)));
        }

        @Test
        @DisplayName("ERR: sin fecha de la primera revisión")
        void sinFecha() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.prescribir(MEDICO, conFechaInicio(null)));
        }

        @Test
        @DisplayName("VL: la primera revisión no puede ser ayer")
        void inicioAyer() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.prescribir(MEDICO, conFechaInicio(HOY.minusDays(1))));
            assertEquals(0, repositorio.vecesGuardado);
        }
    }

    @Nested
    @DisplayName("CA2 - Se conserva la relación con el paciente y el médico responsable")
    class Ca2Persistencia {

        @Test
        @DisplayName("La prescripción se guarda una vez, vinculada al paciente, al médico y al tipo de prueba")
        void guardadaYVinculada() {
            // Ejecutar
            ResultadoPrescripcion resultado = servicio.prescribir(MEDICO, datosValidos());
            // Comprobar
            PrescripcionSeguimiento guardada = repositorio.buscarPorId(resultado.idPrescripcion()).orElseThrow();
            assertAll(
                    () -> assertEquals(1, repositorio.vecesGuardado),
                    () -> assertEquals(PACIENTE, guardada.idPaciente()),
                    () -> assertEquals(MEDICO, guardada.idMedicoPrescriptor()),
                    () -> assertEquals("RX-TORAX", guardada.codigoTipoPrueba()),
                    () -> assertEquals(EstadoPrescripcion.ACTIVA, guardada.estado()));
        }
    }

    @Nested
    @DisplayName("CA3 - La prescripción queda disponible para futuras citas y para su consulta")
    class Ca3Disponible {

        @Test
        @DisplayName("Queda entre las activas y devuelve las próximas fechas previstas")
        void activaConFechas() {
            // Ejecutar
            ResultadoPrescripcion resultado = servicio.prescribir(MEDICO, datosValidos());
            // Comprobar
            LocalDate inicio = HOY.plusMonths(1);
            assertAll(
                    () -> assertEquals(1, repositorio.buscarActivas().size()),
                    () -> assertEquals(List.of(inicio, inicio.plusMonths(6), inicio.plusMonths(12)),
                            resultado.proximasFechas()));
        }

        @Test
        @DisplayName("El médico consulta las de su paciente, de la más reciente a la más antigua")
        void consultaOrdenada() {
            // Preparar
            repositorio.guardar(new PrescripcionSeguimiento("PSG-A", PACIENTE, OTRO_MEDICO, "MAMO",
                    MotivoSeguimiento.CRIBADO, "", new Periodicidad(1, UnidadPeriodicidad.MESES, null), HOY,
                    AHORA.minusDays(10), EstadoPrescripcion.ACTIVA));
            String nueva = servicio.prescribir(MEDICO, datosValidos()).idPrescripcion();
            // Ejecutar
            List<ResultadoPrescripcion> lista = servicio.consultarPorPaciente(MEDICO, PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(nueva, "PSG-A"),
                            lista.stream().map(ResultadoPrescripcion::idPrescripcion).toList()),
                    () -> assertEquals("Mamografía", lista.get(1).nombreTipoPrueba()));
        }

        @Test
        @DisplayName("Una prescripción finalizada se consulta sin próximas fechas")
        void finalizadaSinFechas() {
            // Preparar
            repositorio.guardar(new PrescripcionSeguimiento("PSG-F", PACIENTE, MEDICO, "RETIRADO",
                    MotivoSeguimiento.CRIBADO, "", new Periodicidad(1, UnidadPeriodicidad.MESES, null), HOY,
                    AHORA, EstadoPrescripcion.FINALIZADA));
            // Ejecutar
            ResultadoPrescripcion resultado = servicio.consultarPorPaciente(MEDICO, PACIENTE).get(0);
            // Comprobar
            assertAll(
                    () -> assertTrue(resultado.proximasFechas().isEmpty()),
                    () -> assertEquals("RETIRADO", resultado.nombreTipoPrueba(),
                            "si el tipo no está en el catálogo se muestra su código"));
        }

        @Test
        @DisplayName("Un paciente sin prescripciones devuelve una lista vacía, no un error")
        void sinPrescripciones() {
            // Ejecutar y comprobar
            assertTrue(servicio.consultarPorPaciente(MEDICO, PACIENTE).isEmpty());
        }

        @ParameterizedTest(name = "ERR: consultar con paciente \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"  "})
        void consultaSinPaciente(String paciente) {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.consultarPorPaciente(MEDICO, paciente));
        }
    }

    @Nested
    @DisplayName("CA4 - Sin permisos de médico no se puede prescribir")
    class Ca4Permisos {

        @ParameterizedTest(name = "CE no válida: usuario \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"  ", NO_MEDICO})
        void noMedico(String usuario) {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.prescribir(usuario, datosValidos()));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @Test
        @DisplayName("Los permisos se comprueban antes que los datos")
        void permisosAntesQueDatos() {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.prescribir(NO_MEDICO, null));
        }

        @Test
        @DisplayName("D-11: paciente de otro médico e inexistente dan el mismo error, sin identificadores")
        void pacienteAjeno() {
            // Preparar
            DatosPrescripcion d = datosValidos();
            DatosPrescripcion ajeno = new DatosPrescripcion(PACIENTE_DE_OTRO, d.codigoTipoPrueba(), d.motivo(),
                    d.observaciones(), d.intervalo(), d.unidad(), d.numeroRevisiones(), d.fechaInicio());
            DatosPrescripcion inexistente = new DatosPrescripcion(PACIENTE_INEXISTENTE, d.codigoTipoPrueba(),
                    d.motivo(), d.observaciones(), d.intervalo(), d.unidad(), d.numeroRevisiones(), d.fechaInicio());
            // Ejecutar
            SecurityException e1 = assertThrows(SecurityException.class, () -> servicio.prescribir(MEDICO, ajeno));
            SecurityException e2 = assertThrows(SecurityException.class, () -> servicio.prescribir(MEDICO, inexistente));
            // Comprobar
            assertAll(
                    () -> assertEquals(e1.getMessage(), e2.getMessage()),
                    () -> assertFalse(e1.getMessage().contains(PACIENTE_DE_OTRO)),
                    () -> assertEquals(0, repositorio.vecesGuardado));
        }

        @Test
        @DisplayName("Consultar: un no médico o un paciente ajeno se rechazan por permisos")
        void consultaSinPermisos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarPorPaciente(NO_MEDICO, PACIENTE)),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarPorPaciente(MEDICO, PACIENTE_DE_OTRO)),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarPorPaciente(MEDICO, PACIENTE_INEXISTENTE)),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarPorPaciente(NO_MEDICO, null)));
        }
    }

    @Nested
    @DisplayName("Fábrica con datos de ejemplo")
    class Fabrica {

        @Test
        @DisplayName("Monta el servicio con la prescripción de ejemplo de PAC-1 para MED-1")
        void datosDeEjemplo() {
            // Ejecutar
            IPrescripcionSeguimientoService ejemplo = FabricaPrescripcionSeguimiento.crearConDatosDeEjemplo();
            // Comprobar
            assertAll(
                    () -> assertEquals(FabricaPrescripcionSeguimiento.PRESCRIPCION_EJEMPLO,
                            ejemplo.consultarPorPaciente("MED-1", "PAC-1").get(0).idPrescripcion()),
                    () -> assertFalse(ejemplo.consultarCatalogo().isEmpty()),
                    () -> assertThrows(SecurityException.class, () -> ejemplo.consultarPorPaciente("MED-2", "PAC-1")));
        }

        @Test
        @DisplayName("Con un repositorio compartido no duplica la prescripción de ejemplo")
        void noDuplica() {
            // Preparar
            PrescripcionSeguimientoRepositoryEnMemoria compartido = new PrescripcionSeguimientoRepositoryEnMemoria();
            FabricaPrescripcionSeguimiento.crearConDatosDeEjemplo(compartido, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                    FabricaPrescripcionSeguimiento.registroDeEjemplo(), RELOJ);
            // Ejecutar
            FabricaPrescripcionSeguimiento.crearConDatosDeEjemplo(compartido, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                    FabricaPrescripcionSeguimiento.registroDeEjemplo(), RELOJ);
            // Comprobar
            assertEquals(1, compartido.buscarPorPaciente("PAC-1").size());
        }

        @Test
        @DisplayName("PAC-3 está a cargo de los dos médicos de ejemplo")
        void registroDeEjemplo() {
            // Ejecutar
            IRegistroPacientes registro = FabricaPrescripcionSeguimiento.registroDeEjemplo();
            // Comprobar
            assertAll(
                    () -> assertTrue(registro.esPacienteDelMedico("PAC-3", "MED-1")),
                    () -> assertTrue(registro.esPacienteDelMedico("PAC-3", "MED-2")),
                    () -> assertFalse(registro.esPacienteDelMedico("PAC-2", "MED-1")));
        }
    }
}

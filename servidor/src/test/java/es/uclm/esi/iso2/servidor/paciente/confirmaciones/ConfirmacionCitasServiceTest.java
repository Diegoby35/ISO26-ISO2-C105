package es.uclm.esi.iso2.servidor.paciente.confirmaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.citas.ConsultaCitasPacienteServiceImpl;
import es.uclm.esi.iso2.servidor.paciente.citas.FiltroCitas;
import es.uclm.esi.iso2.servidor.paciente.citas.ResultadoCita;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests unitarios del CU02 - Confirmación de citas programadas (issues #59 y #80). Solo JUnit Jupiter:
 * repositorios en memoria reales, el control de acceso del paciente (D-39) y un reloj fijo. Los casos se agrupan
 * por criterio de aceptación (CA) y aplican clases de equivalencia (CE), valores límite (VL) y conjetura de
 * errores (ERR).
 */
@DisplayName("CU02 - Confirmación de citas programadas")
class ConfirmacionCitasServiceTest {

    private static final String PACIENTE = "PAC-1";
    private static final String OTRO_PACIENTE = "PAC-2";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 8, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private CitaRepositoryEnMemoria citas;
    private ConfirmacionCitaRepositoryEnMemoria confirmaciones;
    private ControlAccesoPacienteRegistrado controlAcceso;
    private IConfirmacionCitasService servicio;

    @BeforeEach
    void setUp() {
        citas = new CitaRepositoryEnMemoria();
        confirmaciones = new ConfirmacionCitaRepositoryEnMemoria();
        controlAcceso = new ControlAccesoPacienteRegistrado(new RegistroPacientesEnMemoria(Map.of(
                PACIENTE, Set.of("MED-1"), OTRO_PACIENTE, Set.of("MED-2"))));
        servicio = new ConfirmacionCitasServiceImpl(controlAcceso, citas, confirmaciones, RELOJ);
    }

    private Cita consulta(String id, String paciente, LocalDateTime fechaHora, EstadoCita estado) {
        return citas.guardar(new Cita(id, paciente, TipoCita.CONSULTA, "MED-1", null, fechaHora, estado));
    }

    private Cita prueba(String id, LocalDateTime fechaHora, String sala) {
        return citas.guardar(new Cita(id, PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, sala, fechaHora,
                EstadoCita.REPROGRAMADA));
    }

    private static List<String> ids(List<CitaConfirmable> lista) {
        return lista.stream().map(CitaConfirmable::idCita).toList();
    }

    @Nested
    @DisplayName("CA1 - El paciente puede confirmar una cita programada desde su agenda")
    class ConfirmarDesdeLaAgenda {

        @Test
        @DisplayName("CE: la agenda muestra sus citas pendientes futuras, de la más próxima a la más lejana")
        void agendaConPendientes() {
            // Preparar
            consulta("C-2", PACIENTE, AHORA.plusDays(5), EstadoCita.PROGRAMADA);
            prueba("C-1", AHORA.plusDays(2), "SALA-ECO-1");
            consulta("C-PASADA", PACIENTE, AHORA.minusDays(1), EstadoCita.PROGRAMADA);
            consulta("C-CANCELADA", PACIENTE, AHORA.plusDays(3), EstadoCita.CANCELADA);
            consulta("C-REALIZADA", PACIENTE, AHORA.minusDays(4), EstadoCita.REALIZADA);
            consulta("C-OTRO", OTRO_PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            // Ejecutar
            ResultadoAgendaConfirmaciones agenda = servicio.consultarAgenda(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(PACIENTE, agenda.idPaciente()),
                    () -> assertEquals(List.of("C-1", "C-2"), ids(agenda.citas())),
                    () -> assertEquals(List.of("C-1", "C-2"), ids(agenda.porConfirmar())),
                    () -> assertTrue(agenda.confirmadas().isEmpty()),
                    () -> assertEquals("Sala o equipo SALA-ECO-1", agenda.citas().get(0).lugar()),
                    () -> assertEquals("Consulta del médico MED-1", agenda.citas().get(1).lugar()),
                    () -> assertEquals(EstadoCita.REPROGRAMADA, agenda.citas().get(0).estado()));
        }

        @Test
        @DisplayName("CE: una prueba todavía sin sala sale con el lugar por asignar")
        void pruebaSinSala() {
            // Preparar
            prueba("C-1", AHORA.plusDays(2), null);
            // Ejecutar
            CitaConfirmable cita = servicio.consultarAgenda(PACIENTE).citas().get(0);
            // Comprobar
            assertEquals(ConfirmacionCitasServiceImpl.SIN_LUGAR, cita.lugar());
        }

        @Test
        @DisplayName("CE: confirma una cita y devuelve el aviso y la agenda actualizada")
        void confirmaUna() {
            // Preparar
            consulta("C-1", PACIENTE, LocalDateTime.of(2026, 12, 10, 9, 30), EstadoCita.PROGRAMADA);
            consulta("C-2", PACIENTE, AHORA.plusDays(5), EstadoCita.PROGRAMADA);
            // Ejecutar
            ResultadoConfirmacion resultado = servicio.confirmar(PACIENTE, List.of("C-1"));
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("C-1"), ids(resultado.confirmadas())),
                    () -> assertEquals(AHORA, resultado.confirmadas().get(0).confirmadaEn()),
                    () -> assertEquals("Ha confirmado su cita del 10/12/2026 09:30.", resultado.aviso()),
                    () -> assertEquals(List.of("C-1"), ids(resultado.agenda().confirmadas())),
                    () -> assertEquals(List.of("C-2"), ids(resultado.agenda().porConfirmar())));
        }

        @Test
        @DisplayName("CE: confirma varias citas a la vez, ignorando repetidas y vacías, en orden de fecha")
        void confirmaVarias() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(5), EstadoCita.PROGRAMADA);
            prueba("C-2", AHORA.plusDays(2), "SALA-ECO-1");
            // Ejecutar
            ResultadoConfirmacion resultado = servicio.confirmar(PACIENTE, Arrays.asList(" C-1 ", "C-2", "C-1", "",
                    null));
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("C-2", "C-1"), ids(resultado.confirmadas())),
                    () -> assertEquals("Ha confirmado 2 citas.", resultado.aviso()),
                    () -> assertTrue(resultado.agenda().porConfirmar().isEmpty()));
        }
    }

    @Nested
    @DisplayName("CA2 - El sistema registra la confirmación asociada a la cita seleccionada")
    class Registro {

        @Test
        @DisplayName("CE: guarda la cita, el paciente, la hora confirmada y el momento, sin cambiar el estado de la cita")
        void guardaLaConfirmacion() {
            // Preparar
            Cita cita = consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            // Ejecutar
            servicio.confirmar(PACIENTE, List.of("C-1"));
            // Comprobar
            assertAll(
                    () -> assertEquals(new ConfirmacionCita("C-1", PACIENTE, cita.getFechaHora(), AHORA),
                            confirmaciones.buscarPorCita("C-1").orElseThrow()),
                    () -> assertEquals(EstadoCita.PROGRAMADA, citas.buscarPorId("C-1").orElseThrow().getEstado()));
        }

        @Test
        @DisplayName("ERR: si una de las elegidas no se puede confirmar, no se confirma ninguna")
        void todasONinguna() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            consulta("C-2", PACIENTE, AHORA.plusDays(4), EstadoCita.CANCELADA);
            // Ejecutar
            assertThrows(IllegalStateException.class, () -> servicio.confirmar(PACIENTE, List.of("C-1", "C-2")));
            // Comprobar
            assertTrue(confirmaciones.buscarPorPaciente(PACIENTE).isEmpty());
        }

        @Test
        @DisplayName("CE: si la cita se reprograma, la confirmación deja de valer y se puede confirmar otra vez")
        void reprogramadaSeVuelveAConfirmar() {
            // Preparar
            Cita cita = consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            servicio.confirmar(PACIENTE, List.of("C-1"));
            cita.reprogramar(AHORA.plusDays(6));
            citas.guardar(cita);
            // Ejecutar
            List<String> porConfirmar = ids(servicio.consultarAgenda(PACIENTE).porConfirmar());
            ResultadoConfirmacion otra = servicio.confirmar(PACIENTE, List.of("C-1"));
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("C-1"), porConfirmar),
                    () -> assertEquals(AHORA.plusDays(6), confirmaciones.buscarPorCita("C-1").orElseThrow()
                            .fechaHoraCita()),
                    () -> assertEquals(List.of("C-1"), ids(otra.agenda().confirmadas())));
        }

        @Test
        @DisplayName("CE: el registro devuelve las confirmaciones de un paciente de la más reciente a la más antigua")
        void registroPorPaciente() {
            // Preparar
            confirmaciones.guardar(new ConfirmacionCita("C-1", PACIENTE, AHORA.plusDays(1), AHORA.minusDays(2)));
            confirmaciones.guardar(new ConfirmacionCita("C-2", PACIENTE, AHORA.plusDays(2), AHORA.minusDays(1)));
            confirmaciones.guardar(new ConfirmacionCita("C-3", OTRO_PACIENTE, AHORA.plusDays(2), AHORA));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(List.of("C-2", "C-1"), confirmaciones.buscarPorPaciente(" " + PACIENTE + " ")
                            .stream().map(ConfirmacionCita::idCita).toList()),
                    () -> assertTrue(confirmaciones.buscarPorPaciente(null).isEmpty()),
                    () -> assertTrue(confirmaciones.buscarPorPaciente(" ").isEmpty()),
                    () -> assertTrue(confirmaciones.buscarPorCita(null).isEmpty()),
                    () -> assertTrue(confirmaciones.buscarPorCita(" ").isEmpty()),
                    () -> assertTrue(confirmaciones.buscarPorCita(" C-1 ").isPresent()),
                    () -> assertThrows(NullPointerException.class, () -> confirmaciones.guardar(null)));
        }
    }

    @Nested
    @DisplayName("CA3 - La cita confirmada se muestra con el estado actualizado en la agenda del paciente")
    class EstadoActualizado {

        @Test
        @DisplayName("CE: en la agenda del CU02 sale confirmada, con el momento de la confirmación")
        void agendaDelCu02() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            servicio.confirmar(PACIENTE, List.of("C-1"));
            // Ejecutar
            CitaConfirmable cita = servicio.consultarAgenda(PACIENTE).citas().get(0);
            // Comprobar
            assertAll(
                    () -> assertTrue(cita.confirmada()),
                    () -> assertEquals(AHORA, cita.confirmadaEn()));
        }

        @Test
        @DisplayName("CE: en la consulta de citas del CU01, que comparte el registro, sale confirmada")
        void consultaDelCu01() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            consulta("C-2", PACIENTE, AHORA.plusDays(4), EstadoCita.PROGRAMADA);
            servicio.confirmar(PACIENTE, List.of("C-1"));
            ConsultaCitasPacienteServiceImpl cu01 = new ConsultaCitasPacienteServiceImpl(controlAcceso, citas,
                    new SolicitudRepositoryEnMemoria(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(), confirmaciones,
                    RELOJ);
            // Ejecutar
            List<ResultadoCita> proximas = cu01.consultarCitas(PACIENTE, FiltroCitas.todas()).proximas();
            // Comprobar
            assertAll(
                    () -> assertTrue(proximas.get(0).confirmada()),
                    () -> assertFalse(proximas.get(1).confirmada()));
        }

        @Test
        @DisplayName("CE: una confirmación deja de valer si la cita se cancela o cambia de hora")
        void confirmacionVigente() {
            // Preparar
            Cita cita = new Cita("C-1", PACIENTE, TipoCita.CONSULTA, "MED-1", null, AHORA.plusDays(3));
            ConfirmacionCita confirmacion = new ConfirmacionCita("C-1", PACIENTE, cita.getFechaHora(), AHORA);
            Cita otraHora = new Cita("C-1", PACIENTE, TipoCita.CONSULTA, "MED-1", null, AHORA.plusDays(4));
            Cita otraCita = new Cita("C-9", PACIENTE, TipoCita.CONSULTA, "MED-1", null, AHORA.plusDays(3));
            Cita cancelada = new Cita("C-1", PACIENTE, TipoCita.CONSULTA, "MED-1", null, AHORA.plusDays(3),
                    EstadoCita.CANCELADA);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(confirmacion.vigentePara(cita)),
                    () -> assertFalse(confirmacion.vigentePara(null)),
                    () -> assertFalse(confirmacion.vigentePara(otraHora)),
                    () -> assertFalse(confirmacion.vigentePara(otraCita)),
                    () -> assertFalse(confirmacion.vigentePara(cancelada)));
        }
    }

    @Nested
    @DisplayName("Permisos (D-39)")
    class Permisos {

        @Test
        @DisplayName("ERR: quien no es paciente no consulta ni confirma")
        void noPaciente() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarAgenda("MED-1")),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarAgenda(null)),
                    () -> assertThrows(SecurityException.class, () -> servicio.confirmar("MED-1", List.of("C-1"))));
            assertTrue(confirmaciones.buscarPorCita("C-1").isEmpty());
        }

        @Test
        @DisplayName("ERR: una cita de otro paciente y una que no existe dan el mismo error, y no se confirma nada")
        void citaAjenaOInexistente() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            consulta("C-OTRO", OTRO_PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            // Ejecutar
            SecurityException ajena = assertThrows(SecurityException.class,
                    () -> servicio.confirmar(PACIENTE, List.of("C-1", "C-OTRO")));
            SecurityException inexistente = assertThrows(SecurityException.class,
                    () -> servicio.confirmar(PACIENTE, List.of("C-NO")));
            // Comprobar
            assertAll(
                    () -> assertEquals(ajena.getMessage(), inexistente.getMessage()),
                    () -> assertFalse(ajena.getMessage().contains("C-OTRO")),
                    () -> assertTrue(confirmaciones.buscarPorCita("C-1").isEmpty()),
                    () -> assertTrue(confirmaciones.buscarPorCita("C-OTRO").isEmpty()));
        }
    }

    @Nested
    @DisplayName("Errores de datos y de estado")
    class Errores {

        @Test
        @DisplayName("ERR: sin ninguna cita elegida (null, vacía o solo huecos) pide elegir una")
        void sinSeleccion() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("Seleccione al menos una cita para confirmar.", assertThrows(
                            IllegalArgumentException.class, () -> servicio.confirmar(PACIENTE, null)).getMessage()),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.confirmar(PACIENTE, List.of())),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.confirmar(PACIENTE, Arrays.asList(" ", null))));
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(value = EstadoCita.class, names = {"CANCELADA", "REALIZADA"})
        @DisplayName("ERR: una cita cancelada o realizada no se confirma")
        void estadoNoConfirmable(EstadoCita estado) {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), estado);
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.confirmar(PACIENTE, List.of("C-1")));
            // Comprobar
            assertTrue(error.getMessage().startsWith("La cita del 11/12/2026 10:00"));
        }

        @Test
        @DisplayName("VL: una cita a esta misma hora ya no se confirma; un minuto después, sí")
        void limiteDeHora() {
            // Preparar
            consulta("C-AHORA", PACIENTE, AHORA, EstadoCita.PROGRAMADA);
            consulta("C-LUEGO", PACIENTE, AHORA.plusMinutes(1), EstadoCita.PROGRAMADA);
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.confirmar(PACIENTE, List.of("C-AHORA")));
            ResultadoConfirmacion luego = servicio.confirmar(PACIENTE, List.of("C-LUEGO"));
            // Comprobar
            assertAll(
                    () -> assertTrue(error.getMessage().contains("ya ha pasado")),
                    () -> assertEquals(List.of("C-LUEGO"), ids(luego.confirmadas())));
        }

        @Test
        @DisplayName("ERR: una cita que ya estaba confirmada no se confirma dos veces")
        void yaConfirmada() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            servicio.confirmar(PACIENTE, List.of("C-1"));
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.confirmar(PACIENTE, List.of("C-1")));
            // Comprobar
            assertTrue(error.getMessage().contains("ya estaba confirmada"));
        }
    }

    @Nested
    @DisplayName("Fábrica y modelo")
    class FabricaYModelo {

        @Test
        @DisplayName("CE: la fábrica monta el paciente de ejemplo con dos citas por confirmar y una confirmada")
        void fabrica() {
            // Preparar
            IConfirmacionCitasService ejemplo = FabricaConfirmacionCitas.crearConDatosDeEjemplo(
                    new CitaRepositoryEnMemoria(), new ConfirmacionCitaRepositoryEnMemoria(),
                    new RegistroPacientesEnMemoria(Map.of(FabricaConfirmacionCitas.PACIENTE_EJEMPLO, Set.of("MED-1"),
                            FabricaConfirmacionCitas.OTRO_PACIENTE_EJEMPLO, Set.of("MED-1"))), RELOJ);
            // Ejecutar
            ResultadoAgendaConfirmaciones agenda = ejemplo.consultarAgenda(FabricaConfirmacionCitas.PACIENTE_EJEMPLO);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(FabricaConfirmacionCitas.CONSULTA_POR_CONFIRMAR,
                            FabricaConfirmacionCitas.PRUEBA_POR_CONFIRMAR), ids(agenda.porConfirmar())),
                    () -> assertEquals(List.of(FabricaConfirmacionCitas.CONSULTA_CONFIRMADA), ids(agenda.confirmadas())),
                    () -> assertThrows(SecurityException.class, () -> ejemplo.confirmar(
                            FabricaConfirmacionCitas.PACIENTE_EJEMPLO,
                            List.of(FabricaConfirmacionCitas.CITA_DE_OTRO_PACIENTE))));
        }

        @Test
        @DisplayName("CE: la fábrica sin parámetros monta el servicio con el reloj del sistema")
        void fabricaPorDefecto() {
            // Ejecutar
            ResultadoAgendaConfirmaciones agenda = FabricaConfirmacionCitas.crearConDatosDeEjemplo()
                    .consultarAgenda(FabricaConfirmacionCitas.PACIENTE_EJEMPLO);
            // Comprobar
            assertEquals(3, agenda.citas().size());
        }

        @Test
        @DisplayName("ERR: el servicio y los resultados rechazan datos obligatorios nulos")
        void obligatorios() {
            // Preparar
            LocalDateTime f = AHORA.plusDays(1);
            ResultadoAgendaConfirmaciones agenda = new ResultadoAgendaConfirmaciones(PACIENTE, List.of());
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConfirmacionCitasServiceImpl(null, citas, confirmaciones, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConfirmacionCitasServiceImpl(controlAcceso, null, confirmaciones, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConfirmacionCitasServiceImpl(controlAcceso, citas, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConfirmacionCitasServiceImpl(controlAcceso, citas, confirmaciones, null)),
                    () -> assertThrows(NullPointerException.class, () -> new ConfirmacionCita(null, PACIENTE, f, f)),
                    () -> assertThrows(NullPointerException.class, () -> new ConfirmacionCita("C", null, f, f)),
                    () -> assertThrows(NullPointerException.class, () -> new ConfirmacionCita("C", PACIENTE, null, f)),
                    () -> assertThrows(NullPointerException.class, () -> new ConfirmacionCita("C", PACIENTE, f, null)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new CitaConfirmable(null, f, TipoCita.CONSULTA, "L", EstadoCita.PROGRAMADA, null)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new CitaConfirmable("C", null, TipoCita.CONSULTA, "L", EstadoCita.PROGRAMADA, null)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new CitaConfirmable("C", f, null, "L", EstadoCita.PROGRAMADA, null)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new CitaConfirmable("C", f, TipoCita.CONSULTA, null, EstadoCita.PROGRAMADA, null)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new CitaConfirmable("C", f, TipoCita.CONSULTA, "L", null, null)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ResultadoAgendaConfirmaciones(null, List.of())),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ResultadoConfirmacion(List.of(), null, "aviso")),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ResultadoConfirmacion(List.of(), agenda, null)),
                    () -> assertNull(new CitaConfirmable("C", f, TipoCita.CONSULTA, "L", EstadoCita.PROGRAMADA, null)
                            .confirmadaEn()));
        }
    }
}

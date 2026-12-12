package es.uclm.esi.iso2.servidor.paciente.cambios;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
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

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;

/**
 * Tests unitarios del CU03 - Solicitud de cambio de citas programadas (issues #60 y #82). Solo JUnit Jupiter:
 * repositorios en memoria reales, el control de acceso del paciente (D-39) y un reloj fijo. Los casos se agrupan
 * por criterio de aceptación (CA) y aplican clases de equivalencia (CE), valores límite (VL) y conjetura de
 * errores (ERR).
 */
@DisplayName("CU03 - Solicitud de cambio de citas programadas")
class SolicitudCambioCitasServiceTest {

    private static final String PACIENTE = "PAC-1";
    private static final String OTRO_PACIENTE = "PAC-2";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 9, 10, 0);
    private static final LocalDate HOY = AHORA.toLocalDate();
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final PreferenciaCambio MANANA_DEL_15 = new PreferenciaCambio(HOY.plusDays(6), FranjaHoraria.MANANA);

    private CitaRepositoryEnMemoria citas;
    private SolicitudCambioRepositoryEnMemoria solicitudes;
    private ControlAccesoPacienteRegistrado controlAcceso;
    private ISolicitudCambioCitasService servicio;

    @BeforeEach
    void setUp() {
        citas = new CitaRepositoryEnMemoria();
        solicitudes = new SolicitudCambioRepositoryEnMemoria();
        controlAcceso = new ControlAccesoPacienteRegistrado(new RegistroPacientesEnMemoria(Map.of(
                PACIENTE, Set.of("MED-1"), OTRO_PACIENTE, Set.of("MED-2"))));
        servicio = new SolicitudCambioCitasServiceImpl(controlAcceso, citas, solicitudes, RELOJ);
    }

    private Cita consulta(String id, String paciente, LocalDateTime fechaHora, EstadoCita estado) {
        return citas.guardar(new Cita(id, paciente, TipoCita.CONSULTA, "MED-1", null, fechaHora, estado));
    }

    private static DatosSolicitudCambio datos(String idCita, String motivo, PreferenciaCambio... preferencias) {
        return new DatosSolicitudCambio(idCita, motivo, Arrays.asList(preferencias));
    }

    @Nested
    @DisplayName("CA1 - El paciente puede solicitar el cambio de una cita ya programada")
    class Solicitar {

        @Test
        @DisplayName("CE: la agenda muestra sus citas pendientes futuras, de la más próxima a la más lejana")
        void agenda() {
            // Preparar
            consulta("C-2", PACIENTE, AHORA.plusDays(5), EstadoCita.REPROGRAMADA);
            citas.guardar(new Cita("C-1", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1", AHORA.plusDays(2),
                    EstadoCita.PROGRAMADA));
            citas.guardar(new Cita("C-3", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, null, AHORA.plusDays(7),
                    EstadoCita.PROGRAMADA));
            consulta("C-PASADA", PACIENTE, AHORA.minusDays(1), EstadoCita.PROGRAMADA);
            consulta("C-CANCELADA", PACIENTE, AHORA.plusDays(3), EstadoCita.CANCELADA);
            consulta("C-OTRO", OTRO_PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            // Ejecutar
            ResultadoAgendaCambios agenda = servicio.consultarAgenda(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(PACIENTE, agenda.idPaciente()),
                    () -> assertEquals(List.of("C-1", "C-2", "C-3"),
                            agenda.citas().stream().map(CitaCambiable::idCita).toList()),
                    () -> assertEquals("Sala o equipo SALA-RX-1", agenda.citas().get(0).lugar()),
                    () -> assertEquals("Consulta del médico MED-1", agenda.citas().get(1).lugar()),
                    () -> assertEquals(SolicitudCambioCitasServiceImpl.SIN_LUGAR, agenda.citas().get(2).lugar()),
                    () -> assertFalse(agenda.citas().get(0).solicitudPendiente()),
                    () -> assertTrue(agenda.solicitudes().isEmpty()));
        }

        @Test
        @DisplayName("CE: registra la solicitud de una cita programada, devuelve el aviso y no cambia la cita")
        void solicita() {
            // Preparar
            Cita cita = consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            // Ejecutar
            ResultadoSolicitudCambio resultado = servicio.solicitarCambio(PACIENTE,
                    datos(" C-1 ", "  Tengo un viaje  ", MANANA_DEL_15));
            // Comprobar
            assertAll(
                    () -> assertTrue(resultado.idSolicitud().startsWith("CAMB-")),
                    () -> assertEquals("C-1", resultado.idCita()),
                    () -> assertEquals(cita.getFechaHora(), resultado.fechaHoraCita()),
                    () -> assertEquals("Tengo un viaje", resultado.motivo()),
                    () -> assertEquals(EstadoSolicitudCambio.PENDIENTE, resultado.estado()),
                    () -> assertEquals(AHORA, resultado.registradaEn()),
                    () -> assertTrue(resultado.aviso().contains("ha quedado registrada")),
                    () -> assertEquals(EstadoCita.PROGRAMADA, citas.buscarPorId("C-1").orElseThrow().getEstado()),
                    () -> assertEquals(cita.getFechaHora(), citas.buscarPorId("C-1").orElseThrow().getFechaHora()));
        }

        @Test
        @DisplayName("CE: también se puede pedir el cambio de una cita reprogramada")
        void reprogramada() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.REPROGRAMADA);
            // Ejecutar
            ResultadoSolicitudCambio resultado = servicio.solicitarCambio(PACIENTE, datos("C-1", "M", MANANA_DEL_15));
            // Comprobar
            assertEquals("C-1", resultado.idCita());
        }

        @Test
        @DisplayName("CE: después de pedirlo, la agenda marca la cita y lista la solicitud con su estado (sin aviso)")
        void agendaConSolicitud() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            servicio.solicitarCambio(PACIENTE, datos("C-1", "Viaje", MANANA_DEL_15));
            // Ejecutar
            ResultadoAgendaCambios agenda = servicio.consultarAgenda(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertTrue(agenda.citas().get(0).solicitudPendiente()),
                    () -> assertEquals(1, agenda.solicitudes().size()),
                    () -> assertEquals(EstadoSolicitudCambio.PENDIENTE, agenda.solicitudes().get(0).estado()),
                    () -> assertNull(agenda.solicitudes().get(0).aviso()));
        }
    }

    @Nested
    @DisplayName("CA2 - El sistema permite indicar la nueva opción preferida")
    class Preferencias {

        @Test
        @DisplayName("CE: guarda hasta tres opciones (día y franja) en el orden indicado")
        void tresOpciones() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            List<PreferenciaCambio> opciones = List.of(MANANA_DEL_15,
                    new PreferenciaCambio(HOY.plusDays(6), FranjaHoraria.TARDE),
                    new PreferenciaCambio(HOY.plusDays(9), FranjaHoraria.INDIFERENTE));
            // Ejecutar
            ResultadoSolicitudCambio resultado = servicio.solicitarCambio(PACIENTE,
                    new DatosSolicitudCambio("C-1", "Trabajo", opciones));
            // Comprobar
            assertEquals(opciones, resultado.preferencias());
        }

        @Test
        @DisplayName("VL: una opción para mañana vale; para hoy, no")
        void limiteDeFecha() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            consulta("C-2", PACIENTE, AHORA.plusDays(4), EstadoCita.PROGRAMADA);
            // Ejecutar
            IllegalArgumentException hoy = assertThrows(IllegalArgumentException.class, () -> servicio.solicitarCambio(
                    PACIENTE, datos("C-1", "M", new PreferenciaCambio(HOY, FranjaHoraria.TARDE))));
            ResultadoSolicitudCambio manana = servicio.solicitarCambio(PACIENTE,
                    datos("C-2", "M", new PreferenciaCambio(HOY.plusDays(1), FranjaHoraria.TARDE)));
            // Comprobar
            assertAll(
                    () -> assertEquals("Las opciones preferidas tienen que ser de mañana en adelante.", hoy.getMessage()),
                    () -> assertEquals("C-2", manana.idCita()));
        }

        @Test
        @DisplayName("ERR: sin opciones, con más de tres, incompletas o repetidas da un error de datos")
        void opcionesNoValidas() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            PreferenciaCambio otra = new PreferenciaCambio(HOY.plusDays(7), FranjaHoraria.TARDE);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.solicitarCambio(PACIENTE, new DatosSolicitudCambio("C-1", "M", null))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.solicitarCambio(PACIENTE, new DatosSolicitudCambio("C-1", "M", List.of()))),
                    () -> assertEquals("Puede indicar como máximo 3 opciones preferidas.", assertThrows(
                            IllegalArgumentException.class, () -> servicio.solicitarCambio(PACIENTE, datos("C-1", "M",
                                    MANANA_DEL_15, otra, new PreferenciaCambio(HOY.plusDays(8), FranjaHoraria.MANANA),
                                    new PreferenciaCambio(HOY.plusDays(9), FranjaHoraria.MANANA)))).getMessage()),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.solicitarCambio(PACIENTE, datos("C-1", "M", MANANA_DEL_15, null))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.solicitarCambio(PACIENTE,
                            datos("C-1", "M", new PreferenciaCambio(null, FranjaHoraria.TARDE)))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.solicitarCambio(PACIENTE,
                            datos("C-1", "M", new PreferenciaCambio(HOY.plusDays(2), null)))),
                    () -> assertEquals("Ha repetido una opción preferida.", assertThrows(IllegalArgumentException.class,
                            () -> servicio.solicitarCambio(PACIENTE, datos("C-1", "M", MANANA_DEL_15, otra,
                                    MANANA_DEL_15))).getMessage()));
            assertTrue(solicitudes.buscarPorPaciente(PACIENTE).isEmpty());
        }

        @Test
        @DisplayName("CE: cada franja tiene su texto para el paciente")
        void etiquetas() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("Mañana", FranjaHoraria.MANANA.etiqueta()),
                    () -> assertEquals("Tarde", FranjaHoraria.TARDE.etiqueta()),
                    () -> assertEquals("Cualquier hora", FranjaHoraria.INDIFERENTE.etiqueta()),
                    () -> assertEquals("Pendiente de revisar", EstadoSolicitudCambio.PENDIENTE.etiqueta()),
                    () -> assertEquals("Atendida", EstadoSolicitudCambio.ATENDIDA.etiqueta()),
                    () -> assertEquals("Rechazada", EstadoSolicitudCambio.RECHAZADA.etiqueta()));
        }
    }

    @Nested
    @DisplayName("CA3 - La petición queda registrada para que la gestione Admisión")
    class Registro {

        @Test
        @DisplayName("CE: Admisión ve las pendientes de todos los pacientes, de la más antigua a la más reciente")
        void pendientesParaAdmision() {
            // Preparar
            solicitudes.anadir(solicitud("S-2", "C-2", OTRO_PACIENTE, AHORA.minusHours(1), EstadoSolicitudCambio.PENDIENTE));
            solicitudes.anadir(solicitud("S-1", "C-1", PACIENTE, AHORA.minusHours(2), EstadoSolicitudCambio.PENDIENTE));
            solicitudes.anadir(solicitud("S-3", "C-3", PACIENTE, AHORA.minusHours(3), EstadoSolicitudCambio.ATENDIDA));
            // Ejecutar
            List<String> pendientes = solicitudes.buscarPendientes().stream().map(SolicitudCambioCita::id).toList();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("S-1", "S-2"), pendientes),
                    () -> assertEquals(List.of("S-1", "S-3"), solicitudes.buscarPorPaciente(" " + PACIENTE + " ")
                            .stream().map(SolicitudCambioCita::id).toList()));
        }

        @Test
        @DisplayName("ERR: una cita con una solicitud pendiente no admite otra; si la anterior ya se atendió, sí")
        void unaPendientePorCita() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            consulta("C-2", PACIENTE, AHORA.plusDays(4), EstadoCita.PROGRAMADA);
            servicio.solicitarCambio(PACIENTE, datos("C-1", "Primera", MANANA_DEL_15));
            solicitudes.anadir(solicitud("S-VIEJA", "C-2", PACIENTE, AHORA.minusDays(3), EstadoSolicitudCambio.RECHAZADA));
            // Ejecutar
            IllegalStateException otra = assertThrows(IllegalStateException.class,
                    () -> servicio.solicitarCambio(PACIENTE, datos("C-1", "Segunda", MANANA_DEL_15)));
            ResultadoSolicitudCambio trasRechazo = servicio.solicitarCambio(PACIENTE, datos("C-2", "Otra", MANANA_DEL_15));
            // Comprobar
            assertAll(
                    () -> assertTrue(otra.getMessage().contains("pendiente de revisar")),
                    () -> assertEquals("C-2", trasRechazo.idCita()),
                    () -> assertThrows(IllegalStateException.class, () -> solicitudes.anadir(
                            solicitud("S-X", "C-1", PACIENTE, AHORA, EstadoSolicitudCambio.PENDIENTE))));
        }

        @Test
        @DisplayName("ERR: el registro trata los identificadores vacíos y rechaza una solicitud nula")
        void registroDatosVacios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(solicitudes.buscarPendientePorCita(null).isEmpty()),
                    () -> assertTrue(solicitudes.buscarPendientePorCita(" ").isEmpty()),
                    () -> assertTrue(solicitudes.buscarPorPaciente(null).isEmpty()),
                    () -> assertTrue(solicitudes.buscarPorPaciente(" ").isEmpty()),
                    () -> assertThrows(NullPointerException.class, () -> solicitudes.anadir(null)));
        }

        private SolicitudCambioCita solicitud(String id, String cita, String paciente, LocalDateTime cuando,
                                              EstadoSolicitudCambio estado) {
            return new SolicitudCambioCita(id, cita, paciente, AHORA.plusDays(3), "M", List.of(MANANA_DEL_15), cuando,
                    estado);
        }
    }

    @Nested
    @DisplayName("Permisos (D-39)")
    class Permisos {

        @Test
        @DisplayName("ERR: quien no es paciente no consulta ni pide cambios")
        void noPaciente() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarAgenda("MED-1")),
                    () -> assertThrows(SecurityException.class,
                            () -> servicio.solicitarCambio("MED-1", datos("C-1", "M", MANANA_DEL_15))));
        }

        @Test
        @DisplayName("ERR: una cita de otro paciente y una que no existe dan el mismo error, sin identificadores")
        void citaAjenaOInexistente() {
            // Preparar
            consulta("C-OTRO", OTRO_PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            // Ejecutar
            SecurityException ajena = assertThrows(SecurityException.class,
                    () -> servicio.solicitarCambio(PACIENTE, datos("C-OTRO", "M", MANANA_DEL_15)));
            SecurityException inexistente = assertThrows(SecurityException.class,
                    () -> servicio.solicitarCambio(PACIENTE, datos("C-NO", "M", MANANA_DEL_15)));
            // Comprobar
            assertAll(
                    () -> assertEquals(ajena.getMessage(), inexistente.getMessage()),
                    () -> assertFalse(ajena.getMessage().contains("C-OTRO")),
                    () -> assertTrue(solicitudes.buscarPendientes().isEmpty()));
        }
    }

    @Nested
    @DisplayName("Errores de datos y de estado")
    class Errores {

        @Test
        @DisplayName("ERR: sin datos, sin cita o sin motivo pide lo que falta")
        void faltanDatos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.solicitarCambio(PACIENTE, null)),
                    () -> assertEquals("Indique la cita que quiere cambiar.", assertThrows(IllegalArgumentException.class,
                            () -> servicio.solicitarCambio(PACIENTE, datos(" ", "M", MANANA_DEL_15))).getMessage()),
                    () -> assertEquals("Indique el motivo del cambio.", assertThrows(IllegalArgumentException.class,
                            () -> servicio.solicitarCambio(PACIENTE, datos("C-1", null, MANANA_DEL_15))).getMessage()));
        }

        @Test
        @DisplayName("VL: un motivo de 500 caracteres vale; de 501, no")
        void limiteDelMotivo() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            String largo = "m".repeat(SolicitudCambioCitasServiceImpl.MAX_MOTIVO + 1);
            String justo = "m".repeat(SolicitudCambioCitasServiceImpl.MAX_MOTIVO);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.solicitarCambio(PACIENTE, datos("C-1", largo, MANANA_DEL_15))),
                    () -> assertEquals(justo, servicio.solicitarCambio(PACIENTE, datos("C-1", justo, MANANA_DEL_15))
                            .motivo()));
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(value = EstadoCita.class, names = {"CANCELADA", "REALIZADA"})
        @DisplayName("ERR: una cita cancelada o realizada no admite cambio")
        void estadoNoCambiable(EstadoCita estado) {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), estado);
            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class,
                    () -> servicio.solicitarCambio(PACIENTE, datos("C-1", "M", MANANA_DEL_15)));
        }

        @Test
        @DisplayName("VL: una cita a esta misma hora ya no admite cambio; un minuto después, sí")
        void limiteDeHora() {
            // Preparar
            consulta("C-AHORA", PACIENTE, AHORA, EstadoCita.PROGRAMADA);
            consulta("C-LUEGO", PACIENTE, AHORA.plusMinutes(1), EstadoCita.PROGRAMADA);
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.solicitarCambio(PACIENTE, datos("C-AHORA", "M", MANANA_DEL_15)));
            // Comprobar
            assertAll(
                    () -> assertTrue(error.getMessage().contains("ya ha pasado")),
                    () -> assertEquals("C-LUEGO",
                            servicio.solicitarCambio(PACIENTE, datos("C-LUEGO", "M", MANANA_DEL_15)).idCita()));
        }
    }

    @Nested
    @DisplayName("Fábrica y modelo")
    class FabricaYModelo {

        @Test
        @DisplayName("CE: la fábrica monta el paciente de ejemplo con una cita cambiable y otra con solicitud pendiente")
        void fabrica() {
            // Preparar
            ISolicitudCambioCitasService ejemplo = FabricaSolicitudCambioCitas.crearConDatosDeEjemplo(
                    new CitaRepositoryEnMemoria(), new SolicitudCambioRepositoryEnMemoria(),
                    new RegistroPacientesEnMemoria(Map.of(FabricaSolicitudCambioCitas.PACIENTE_EJEMPLO, Set.of("MED-1"),
                            FabricaSolicitudCambioCitas.OTRO_PACIENTE_EJEMPLO, Set.of("MED-1"))), RELOJ);
            // Ejecutar
            ResultadoAgendaCambios agenda = ejemplo.consultarAgenda(FabricaSolicitudCambioCitas.PACIENTE_EJEMPLO);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(FabricaSolicitudCambioCitas.CONSULTA_CAMBIABLE,
                            FabricaSolicitudCambioCitas.PRUEBA_CON_SOLICITUD),
                            agenda.citas().stream().map(CitaCambiable::idCita).toList()),
                    () -> assertFalse(agenda.citas().get(0).solicitudPendiente()),
                    () -> assertTrue(agenda.citas().get(1).solicitudPendiente()),
                    () -> assertEquals(FabricaSolicitudCambioCitas.SOLICITUD_EJEMPLO,
                            agenda.solicitudes().get(0).idSolicitud()),
                    () -> assertThrows(SecurityException.class, () -> ejemplo.solicitarCambio(
                            FabricaSolicitudCambioCitas.PACIENTE_EJEMPLO,
                            datos(FabricaSolicitudCambioCitas.CITA_DE_OTRO_PACIENTE, "M", MANANA_DEL_15))));
        }

        @Test
        @DisplayName("CE: la fábrica sin parámetros monta el servicio con el reloj del sistema")
        void fabricaPorDefecto() {
            // Ejecutar
            ResultadoAgendaCambios agenda = FabricaSolicitudCambioCitas.crearConDatosDeEjemplo()
                    .consultarAgenda(FabricaSolicitudCambioCitas.PACIENTE_EJEMPLO);
            // Comprobar
            assertEquals(2, agenda.citas().size());
        }

        @Test
        @DisplayName("ERR: el servicio y los resultados rechazan datos obligatorios nulos")
        void obligatorios() {
            // Preparar
            LocalDateTime f = AHORA.plusDays(1);
            List<PreferenciaCambio> p = List.of(MANANA_DEL_15);
            EstadoSolicitudCambio pe = EstadoSolicitudCambio.PENDIENTE;
            EstadoCita pr = EstadoCita.PROGRAMADA;
            TipoCita co = TipoCita.CONSULTA;
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> new SolicitudCambioCitasServiceImpl(null, citas, solicitudes, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new SolicitudCambioCitasServiceImpl(controlAcceso, null, solicitudes, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new SolicitudCambioCitasServiceImpl(controlAcceso, citas, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new SolicitudCambioCitasServiceImpl(controlAcceso, citas, solicitudes, null)),
                    () -> assertThrows(NullPointerException.class, () -> new SolicitudCambioCita(null, "C", "P", f, "M", p, f, pe)),
                    () -> assertThrows(NullPointerException.class, () -> new SolicitudCambioCita("S", null, "P", f, "M", p, f, pe)),
                    () -> assertThrows(NullPointerException.class, () -> new SolicitudCambioCita("S", "C", null, f, "M", p, f, pe)),
                    () -> assertThrows(NullPointerException.class, () -> new SolicitudCambioCita("S", "C", "P", null, "M", p, f, pe)),
                    () -> assertThrows(NullPointerException.class, () -> new SolicitudCambioCita("S", "C", "P", f, null, p, f, pe)),
                    () -> assertThrows(NullPointerException.class, () -> new SolicitudCambioCita("S", "C", "P", f, "M", null, f, pe)),
                    () -> assertThrows(NullPointerException.class, () -> new SolicitudCambioCita("S", "C", "P", f, "M", p, null, pe)),
                    () -> assertThrows(NullPointerException.class, () -> new SolicitudCambioCita("S", "C", "P", f, "M", p, f, null)),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoSolicitudCambio(null, "C", f, "M", p, f, pe, null)),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoSolicitudCambio("S", null, f, "M", p, f, pe, null)),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoSolicitudCambio("S", "C", null, "M", p, f, pe, null)),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoSolicitudCambio("S", "C", f, null, p, f, pe, null)),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoSolicitudCambio("S", "C", f, "M", null, f, pe, null)),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoSolicitudCambio("S", "C", f, "M", p, null, pe, null)),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoSolicitudCambio("S", "C", f, "M", p, f, null, null)),
                    () -> assertThrows(NullPointerException.class, () -> new CitaCambiable(null, f, co, "L", pr, false)),
                    () -> assertThrows(NullPointerException.class, () -> new CitaCambiable("C", null, co, "L", pr, false)),
                    () -> assertThrows(NullPointerException.class, () -> new CitaCambiable("C", f, null, "L", pr, false)),
                    () -> assertThrows(NullPointerException.class, () -> new CitaCambiable("C", f, co, null, pr, false)),
                    () -> assertThrows(NullPointerException.class, () -> new CitaCambiable("C", f, co, "L", null, false)),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoAgendaCambios(null, List.of(), List.of())));
        }
    }
}

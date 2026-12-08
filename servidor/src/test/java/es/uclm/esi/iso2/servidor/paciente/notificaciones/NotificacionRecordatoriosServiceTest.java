package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.EnvioNotificacionesSimulado;
import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.PacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests del servicio del CU05 (D-43). "Ahora" es el 01/12/2026 a las 10:00 (Europe/Madrid). PAC-1 tiene correo y
 * teléfono y una prueba (TAC abdominal con contraste) el 02/12 a las 09:00; PAC-2 no tiene correo ni teléfono y
 * tiene una consulta el 02/12 a las 09:30. Las dos están a menos de 24 horas.
 */
@DisplayName("CU05 - Servicio de notificaciones y recordatorios de citas")
class NotificacionRecordatoriosServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);

    private CitaRepositoryEnMemoria citaRepo;
    private NotificacionCitaRepositoryEnMemoria notifRepo;
    private EnvioNotificacionesSimulado envio;
    private INotificacionRecordatoriosService servicio;

    @BeforeEach
    void setUp() {
        citaRepo = new CitaRepositoryEnMemoria();
        PacienteRepositoryEnMemoria pacienteRepo = new PacienteRepositoryEnMemoria(Map.of());
        SolicitudRepositoryEnMemoria solicitudRepo = new SolicitudRepositoryEnMemoria();
        notifRepo = new NotificacionCitaRepositoryEnMemoria();
        envio = new EnvioNotificacionesSimulado();

        pacienteRepo.darDeAlta(new FichaPaciente("PAC-1", new DocumentoIdentidad("12345678Z"), "Ana", "García",
                LocalDate.of(1990, 5, 10), "600111222", "ana@ejemplo.es"));
        pacienteRepo.darDeAlta(new FichaPaciente("PAC-2", new DocumentoIdentidad("87654321X"), "Luis", "Pérez",
                LocalDate.of(1985, 3, 20), "", ""));
        solicitudRepo.guardar(new SolicitudPruebaDiagnostica("SOL-1", "PAC-1", "MED-1", "TAC-ABD",
                "Dolor abdominal", "Estudio diagnóstico", Prioridad.ORDINARIA,
                LocalDateTime.of(2026, 11, 20, 9, 0), EstadoSolicitud.CITADA));
        citaRepo.guardar(new Cita("CIT-1", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, "MED-1", "SALA-TC1",
                LocalDateTime.of(2026, 12, 2, 9, 0), EstadoCita.PROGRAMADA, "SOL-1"));
        citaRepo.guardar(new Cita("CIT-2", "PAC-2", TipoCita.CONSULTA, "MED-1", "CONS-2",
                LocalDateTime.of(2026, 12, 2, 9, 30), EstadoCita.PROGRAMADA, null));

        servicio = new NotificacionRecordatoriosServiceImpl(citaRepo, pacienteRepo, solicitudRepo,
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), notifRepo, envio, RELOJ);
    }

    /** Programa y envía el recordatorio de CIT-1 por la app y devuelve su identificador. */
    private String recordatorioEnviadoDePac1() {
        ResultadoNotificacionCita prog = servicio.programarRecordatorioSegunAntelacion("CIT-1", 24, CanalNotificacion.APP_MOVIL);
        return servicio.remitirNotificacionAlCanal(prog.idNotificacion()).idNotificacion();
    }

    @Nested
    @DisplayName("Programación y envío (los hace el sistema)")
    class ProgramacionYEnvio {

        @Test
        @DisplayName("programa el recordatorio con las instrucciones de la prueba y lo envía por el canal simulado")
        void programaYRemite() {
            // Ejecutar
            ResultadoNotificacionCita prog = servicio.programarRecordatorioSegunAntelacion(
                    "CIT-1", 24, CanalNotificacion.CORREO_ELECTRONICO);
            ResultadoNotificacionCita enviada = servicio.remitirNotificacionAlCanal(prog.idNotificacion());
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoNotificacion.PROGRAMADA, prog.estado()),
                    () -> assertTrue(prog.instruccionesPreparacion().contains("Ayuno de 6 horas")),
                    () -> assertTrue(prog.instruccionesPreparacion().contains("contraste")),
                    () -> assertTrue(prog.instruccionesPreparacion().contains("consentimiento informado")),
                    () -> assertEquals(EstadoNotificacion.ENVIADA, enviada.estado()),
                    () -> assertEquals(AHORA, enviada.fechaEnvioReal()),
                    () -> assertEquals(1, envio.envios().size()),
                    () -> assertEquals("ana@ejemplo.es", envio.envios().get(0).direccion()));
        }

        @ParameterizedTest(name = "{0} se envía a {1}")
        @CsvSource({"APP_MOVIL, PAC-1", "CORREO_ELECTRONICO, ana@ejemplo.es", "SMS, 600111222"})
        @DisplayName("cada canal envía a la dirección del paciente que le corresponde")
        void direccionPorCanal(CanalNotificacion canal, String direccion) {
            // Ejecutar
            ResultadoNotificacionCita prog = servicio.programarRecordatorioSegunAntelacion("CIT-1", 24, canal);
            servicio.remitirNotificacionAlCanal(prog.idNotificacion());
            // Comprobar
            assertAll(
                    () -> assertEquals("NOTIF-CIT-1-202612020900-24H-" + canal.name(), prog.idNotificacion()),
                    () -> assertEquals(direccion, envio.envios().get(0).direccion()),
                    () -> assertEquals(canal, envio.envios().get(0).notificacion().canal()));
        }

        @ParameterizedTest(name = "{0} sin dato de contacto")
        @CsvSource({
                "CORREO_ELECTRONICO, El paciente no dispone de correo electrónico configurado",
                "SMS, El paciente no dispone de teléfono móvil configurado"})
        @DisplayName("ERR: no programa por un canal si al paciente le falta ese dato de contacto")
        void canalSinContacto(CanalNotificacion canal, String mensaje) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> servicio.programarRecordatorioSegunAntelacion("CIT-2", 24, canal));
            assertEquals(mensaje, ex.getMessage());
        }

        @ParameterizedTest(name = "cita {0}")
        @EnumSource(value = EstadoCita.class, names = {"CANCELADA", "REALIZADA"})
        @DisplayName("ERR: no programa recordatorios de citas canceladas o realizadas")
        void estadoNoProgramable(EstadoCita estado) {
            // Preparar
            citaRepo.guardar(new Cita("CIT-3", "PAC-1", TipoCita.CONSULTA, "MED-1", null,
                    LocalDateTime.of(2026, 12, 2, 9, 0), estado));
            // Ejecutar y comprobar
            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> servicio.programarRecordatorioSegunAntelacion("CIT-3", 24, CanalNotificacion.APP_MOVIL));
            assertEquals("No se puede programar recordatorio para una cita en estado " + estado, ex.getMessage());
        }

        @ParameterizedTest(name = "antelación {0}")
        @ValueSource(ints = {0, -1, -24})
        @DisplayName("ERR: la antelación tiene que ser de al menos una hora")
        void antelacionNoValida(int antelacion) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> servicio.programarRecordatorioSegunAntelacion("CIT-1", antelacion, CanalNotificacion.APP_MOVIL));
            assertEquals("La antelación configurada debe ser mayor que 0 horas", ex.getMessage());
        }

        @Test
        @DisplayName("ERR: una cita que no existe")
        void citaInexistente() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> servicio.programarRecordatorioSegunAntelacion("NO-EXISTE", 24, CanalNotificacion.APP_MOVIL));
            assertEquals("No existe la cita indicada: NO-EXISTE", ex.getMessage());
        }

        @Test
        @DisplayName("ERR: si la cita se cancela después de programar, no se envía y el recordatorio se anula")
        void citaCanceladaDespuesDeProgramar() {
            // Preparar
            ResultadoNotificacionCita prog = servicio.programarRecordatorioSegunAntelacion("CIT-1", 24, CanalNotificacion.APP_MOVIL);
            citaRepo.guardar(new Cita("CIT-1", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, "MED-1", "SALA-TC1",
                    LocalDateTime.of(2026, 12, 2, 9, 0), EstadoCita.CANCELADA, "SOL-1"));
            // Ejecutar
            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> servicio.remitirNotificacionAlCanal(prog.idNotificacion()));
            // Comprobar
            assertAll(
                    () -> assertEquals("La cita asociada ha sido cancelada; notificación anulada", ex.getMessage()),
                    () -> assertEquals(EstadoNotificacion.CANCELADA, notifRepo.buscarPorId(prog.idNotificacion()).orElseThrow().estado()),
                    () -> assertTrue(envio.envios().isEmpty()));
        }
    }

    @Nested
    @DisplayName("Procesamiento periódico de recordatorios pendientes")
    class Procesamiento {

        @Test
        @DisplayName("programa y remite los de las citas dentro de la antelación, sin duplicar en la siguiente pasada")
        void sinDuplicar() {
            // Ejecutar
            ResultadoProgramacionRecordatorios primera = servicio.procesarRecordatoriosPendientes(24, CanalNotificacion.APP_MOVIL);
            ResultadoProgramacionRecordatorios segunda = servicio.procesarRecordatoriosPendientes(24, CanalNotificacion.APP_MOVIL);
            // Comprobar
            assertAll(
                    () -> assertEquals(2, primera.recordatoriosProgramados()),
                    () -> assertEquals(2, primera.notificacionesRemitidas()),
                    () -> assertEquals(0, segunda.recordatoriosProgramados()),
                    () -> assertEquals(0, segunda.notificacionesRemitidas()),
                    () -> assertEquals(2, envio.envios().size()));
        }

        @ParameterizedTest(name = "con {0} h de antelación se programan {1}")
        @CsvSource({"1, 0", "23, 1", "24, 2", "72, 2"})
        @DisplayName("solo programa las citas que ya están dentro de la antelación configurada")
        void segunAntelacion(int antelacion, int programados) {
            ResultadoProgramacionRecordatorios res = servicio.procesarRecordatoriosPendientes(antelacion, CanalNotificacion.APP_MOVIL);
            assertEquals(programados, res.recordatoriosProgramados());
        }

        @ParameterizedTest(name = "cita {0}")
        @EnumSource(value = EstadoCita.class, names = {"CANCELADA", "REALIZADA"})
        @DisplayName("no programa ni envía nada de las citas canceladas o realizadas")
        void ignoraEstados(EstadoCita estado) {
            // Preparar
            citaRepo.guardar(new Cita("CIT-2", "PAC-2", TipoCita.CONSULTA, "MED-1", "CONS-2",
                    LocalDateTime.of(2026, 12, 2, 9, 30), estado, null));
            // Ejecutar
            ResultadoProgramacionRecordatorios res = servicio.procesarRecordatoriosPendientes(24, CanalNotificacion.APP_MOVIL);
            // Comprobar
            assertAll(
                    () -> assertEquals(1, res.recordatoriosProgramados()),
                    () -> assertTrue(notifRepo.buscarPorCita("CIT-2").isEmpty()));
        }

        @Test
        @DisplayName("una cita cuyo paciente no tiene el dato del canal cuenta como omitida y no para el resto")
        void omiteSinContacto() {
            ResultadoProgramacionRecordatorios res = servicio.procesarRecordatoriosPendientes(24, CanalNotificacion.SMS);
            assertAll(
                    () -> assertEquals(1, res.notificacionesRemitidas()),
                    () -> assertEquals(1, res.citasOmitidas()));
        }
    }

    @Nested
    @DisplayName("Buzón del paciente")
    class Buzon {

        @Test
        @DisplayName("consultar el buzón no cambia el estado de los recordatorios (un GET no cambia datos)")
        void consultarNoMarcaComoLeida() {
            // Preparar
            String id = recordatorioEnviadoDePac1();
            // Ejecutar
            servicio.recibirRecordatorios("PAC-1", "PAC-1");
            List<ResultadoNotificacionCita> otraVez = servicio.recibirRecordatorios("PAC-1", "PAC-1");
            // Comprobar
            assertAll(
                    () -> assertEquals(1, otraVez.size()),
                    () -> assertEquals(EstadoNotificacion.ENVIADA, otraVez.get(0).estado()),
                    () -> assertEquals(EstadoNotificacion.ENVIADA, notifRepo.buscarPorId(id).orElseThrow().estado()));
        }

        @Test
        @DisplayName("los recordatorios programados que aún no se han enviado no salen en el buzón")
        void noMuestraProgramados() {
            servicio.programarRecordatorioSegunAntelacion("CIT-1", 24, CanalNotificacion.APP_MOVIL);
            assertTrue(servicio.recibirRecordatorios("PAC-1", "PAC-1").isEmpty());
        }

        @Test
        @DisplayName("marcar como leído cambia el estado; repetirlo no cambia nada")
        void marcaComoLeida() {
            // Preparar
            String id = recordatorioEnviadoDePac1();
            // Ejecutar
            ResultadoNotificacionCita leida = servicio.marcarComoLeida("PAC-1", id);
            ResultadoNotificacionCita otraVez = servicio.marcarComoLeida("PAC-1", id);
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoNotificacion.LEIDA, leida.estado()),
                    () -> assertEquals(EstadoNotificacion.LEIDA, otraVez.estado()),
                    () -> assertEquals(EstadoNotificacion.LEIDA, servicio.recibirRecordatorios("PAC-1", "PAC-1").get(0).estado()));
        }

        @ParameterizedTest(name = "recordatorio {0}")
        @ValueSource(strings = {"NOTIF-NO-EXISTE", "ajeno", "programado"})
        @DisplayName("ERR: el mismo error para un recordatorio inexistente, de otro paciente o sin enviar")
        void marcarNoEncontrada(String caso) {
            // Preparar
            String id = switch (caso) {
                case "ajeno" -> recordatorioEnviadoDePac1();
                case "programado" -> servicio.programarRecordatorioSegunAntelacion("CIT-2", 24, CanalNotificacion.APP_MOVIL).idNotificacion();
                default -> caso;
            };
            String solicitante = "ajeno".equals(caso) ? "PAC-2" : "programado".equals(caso) ? "PAC-2" : "PAC-1";
            // Ejecutar y comprobar
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> servicio.marcarComoLeida(solicitante, id));
            assertEquals(NotificacionRecordatoriosServiceImpl.NOTIFICACION_NO_ENCONTRADA, ex.getMessage());
        }

        @ParameterizedTest(name = "solicitante \"{0}\"")
        @ValueSource(strings = {"", "  "})
        @DisplayName("ERR: sin solicitante no se marca nada")
        void marcarSinSolicitante(String solicitante) {
            SecurityException ex = assertThrows(SecurityException.class,
                    () -> servicio.marcarComoLeida(solicitante, "NOTIF-CIT-1-24H-APP_MOVIL"));
            assertEquals(NotificacionRecordatoriosServiceImpl.ACCESO_DENEGADO, ex.getMessage());
        }

        @Test
        @DisplayName("ERR: un paciente no puede ver el buzón de otro")
        void buzonAjeno() {
            SecurityException ex = assertThrows(SecurityException.class,
                    () -> servicio.recibirRecordatorios("PAC-2", "PAC-1"));
            assertEquals(NotificacionRecordatoriosServiceImpl.ACCESO_DENEGADO, ex.getMessage());
        }
    }

    @Nested
    @DisplayName("Instrucciones de preparación")
    class Instrucciones {

        @Test
        @DisplayName("el paciente consulta las instrucciones de su prueba")
        void propias() {
            ResultadoInstruccionesPreparacion inst = servicio.consultarInstruccionesPreparacion("PAC-1", "PAC-1", "CIT-1");
            assertAll(
                    () -> assertEquals("TAC abdominal con contraste", inst.nombrePruebaOConsulta()),
                    () -> assertEquals("Ayuno de 6 horas", inst.preparacionPrevia()),
                    () -> assertNotNull(inst.resumenFormateado()));
        }

        @ParameterizedTest(name = "cita {0}")
        @ValueSource(strings = {"CIT-2", "NO-EXISTE"})
        @DisplayName("ERR: una cita de otro paciente y una que no existe dan el mismo error")
        void mismoErrorAjenaOInexistente(String cita) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> servicio.consultarInstruccionesPreparacion("PAC-1", "PAC-1", cita));
            assertEquals(NotificacionRecordatoriosServiceImpl.CITA_NO_ENCONTRADA, ex.getMessage());
        }

        @Test
        @DisplayName("ERR: un paciente no puede pedir las instrucciones en nombre de otro")
        void enNombreDeOtro() {
            SecurityException ex = assertThrows(SecurityException.class,
                    () -> servicio.consultarInstruccionesPreparacion("PAC-2", "PAC-1", "CIT-1"));
            assertEquals(NotificacionRecordatoriosServiceImpl.ACCESO_DENEGADO, ex.getMessage());
        }
    }
}

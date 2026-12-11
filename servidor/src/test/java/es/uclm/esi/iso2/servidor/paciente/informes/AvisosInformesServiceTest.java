package es.uclm.esi.iso2.servidor.paciente.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.informe.EstadoInforme;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.notificacion.AvisoInforme;
import es.uclm.esi.iso2.servidor.notificacion.AvisoInformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.IEnvioAvisosInforme;
import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.PacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests del CU06 - Notificación de disponibilidad de informes (D-49), agrupados por criterio de aceptación de la
 * issue #63. Usan los repositorios en memoria y un doble del envío escrito a mano.
 */
@DisplayName("CU06 - Notificación de disponibilidad de informes")
class AvisosInformesServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 10, 9, 30);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);

    /** Doble del envío: guarda los avisos enviados y, si se le indica, rechaza el envío como un sistema caído. */
    private static final class EnvioFalso implements IEnvioAvisosInforme {
        private final List<AvisoInforme> enviados = new ArrayList<>();
        private boolean rechazar;

        @Override
        public void enviar(AvisoInforme aviso, FichaPaciente destinatario) {
            if (rechazar) {
                throw new IllegalStateException("Servicio de mensajería no disponible");
            }
            enviados.add(aviso);
        }
    }

    private InformeRepositoryEnMemoria informes;
    private SolicitudRepositoryEnMemoria solicitudes;
    private PacienteRepositoryEnMemoria pacientes;
    private AvisoInformeRepositoryEnMemoria avisos;
    private EnvioFalso envio;
    private IAvisosInformesService servicio;

    @BeforeEach
    void setUp() {
        informes = new InformeRepositoryEnMemoria();
        solicitudes = new SolicitudRepositoryEnMemoria();
        pacientes = new PacienteRepositoryEnMemoria(Map.of());
        avisos = new AvisoInformeRepositoryEnMemoria();
        envio = new EnvioFalso();
        paciente("PAC-1", "600000001", "ana@example.org");
        paciente("PAC-2", "", "");
        solicitud("SOL-RX", "PAC-1", "RX-TORAX");
        solicitud("SOL-ECO", "PAC-1", "ECO-ABD");
        solicitud("SOL-MAMO", "PAC-2", "MAMO");
        servicio = FabricaAvisosInformes.crear(informes, solicitudes, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                pacientes, avisos, envio, RELOJ);
    }

    private void paciente(String id, String telefono, String correo) {
        String documento = switch (id) {
            case "PAC-1" -> "00000000T";
            case "PAC-2" -> "00000001R";
            default -> "00000002W";
        };
        pacientes.darDeAlta(new FichaPaciente(id, new DocumentoIdentidad(documento), "Nombre", "Apellidos",
                LocalDate.of(1980, 1, 1), telefono, correo));
    }

    private void solicitud(String id, String idPaciente, String tipo) {
        solicitudes.guardar(new SolicitudPruebaDiagnostica(id, idPaciente, "MED-1", tipo, "Indicación",
                "Justificación", Prioridad.ORDINARIA, AHORA.minusDays(10), EstadoSolicitud.INFORMADA));
    }

    /** Versión firmada de un informe, firmada hace {@code dias} días. */
    private void firmado(String idInforme, String idCita, String idSolicitud, String idPaciente, int version,
                         int dias) {
        LocalDateTime firma = AHORA.minusDays(dias);
        informes.guardar(new Informe(idInforme, idCita, idSolicitud, idPaciente, version,
                version == 1 ? null : "ANTERIOR", EstadoInforme.FIRMADO, "Hallazgos", "Conclusión",
                "Recomendaciones", "MED-1", firma, firma));
    }

    private void borrador(String idInforme, String idCita, String idSolicitud, String idPaciente) {
        informes.guardar(Informe.primerBorrador(idInforme, idCita, idSolicitud, idPaciente, "Borrador", null, null,
                "MED-1", AHORA.minusDays(1)));
    }

    private ResultadoProcesamientoAvisos procesar() {
        return servicio.procesarInformesDisponibles(CanalNotificacion.APP_MOVIL);
    }

    private static List<String> ids(List<ResultadoAvisoInforme> lista) {
        return lista.stream().map(ResultadoAvisoInforme::idAviso).toList();
    }

    @Nested
    @DisplayName("CA1 - El paciente recibe una notificación cuando un informe médico está disponible")
    class RecibirAviso {

        @Test
        @DisplayName("un informe firmado genera un aviso enviado al paciente por el canal indicado")
        void informeFirmado() {
            // Preparar
            firmado("INF-1", "CITA-RX", "SOL-RX", "PAC-1", 1, 2);
            // Ejecutar
            ResultadoProcesamientoAvisos resultado = procesar();
            // Comprobar
            ResultadoAvisoInforme aviso = resultado.avisosEnviados().get(0);
            assertAll(
                    () -> assertEquals(1, resultado.avisosEnviados().size()),
                    () -> assertEquals(0, resultado.noAvisados()),
                    () -> assertEquals("AVISO-INF-1", aviso.idAviso()),
                    () -> assertEquals("INF-1", aviso.idInforme()),
                    () -> assertEquals("CITA-RX", aviso.idCita()),
                    () -> assertEquals("PAC-1", aviso.idPaciente()),
                    () -> assertEquals("Radiografía de tórax", aviso.nombrePrueba()),
                    () -> assertEquals(1, aviso.versionInforme()),
                    () -> assertFalse(aviso.actualizacion()),
                    () -> assertEquals(CanalNotificacion.APP_MOVIL, aviso.canal()),
                    () -> assertEquals(AHORA, aviso.fechaEnvio()),
                    () -> assertFalse(aviso.leido()),
                    () -> assertEquals(1, envio.enviados.size()));
        }

        @Test
        @DisplayName("un informe en borrador no genera ningún aviso")
        void borradorNoAvisa() {
            // Preparar
            borrador("INF-1", "CITA-ECO", "SOL-ECO", "PAC-1");
            // Ejecutar
            ResultadoProcesamientoAvisos resultado = procesar();
            // Comprobar
            assertAll(
                    () -> assertTrue(resultado.avisosEnviados().isEmpty()),
                    () -> assertTrue(envio.enviados.isEmpty()));
        }

        @Test
        @DisplayName("una segunda pasada no repite el aviso de un informe ya avisado")
        void sinDuplicados() {
            // Preparar
            firmado("INF-1", "CITA-RX", "SOL-RX", "PAC-1", 1, 2);
            procesar();
            // Ejecutar
            ResultadoProcesamientoAvisos segunda = procesar();
            // Comprobar
            assertAll(
                    () -> assertTrue(segunda.avisosEnviados().isEmpty()),
                    () -> assertEquals(1, envio.enviados.size()),
                    () -> assertEquals(1, servicio.consultarAvisos("PAC-1").size()));
        }

        @Test
        @DisplayName("si el médico firma una corrección, llega un aviso nuevo de informe actualizado")
        void correccion() {
            // Preparar
            firmado("INF-1", "CITA-RX", "SOL-RX", "PAC-1", 1, 5);
            procesar();
            firmado("INF-2", "CITA-RX", "SOL-RX", "PAC-1", 2, 1);
            // Ejecutar
            ResultadoProcesamientoAvisos resultado = procesar();
            // Comprobar
            ResultadoAvisoInforme aviso = resultado.avisosEnviados().get(0);
            assertAll(
                    () -> assertEquals("AVISO-INF-2", aviso.idAviso()),
                    () -> assertEquals(2, aviso.versionInforme()),
                    () -> assertTrue(aviso.actualizacion()),
                    () -> assertEquals(List.of("AVISO-INF-1", "AVISO-INF-2"),
                            ids(servicio.consultarAvisos("PAC-1")).stream().sorted().toList()));
        }

        @Test
        @DisplayName("si hay varias versiones firmadas sin avisar, solo se avisa de la vigente")
        void soloVigente() {
            // Preparar
            firmado("INF-1", "CITA-RX", "SOL-RX", "PAC-1", 1, 5);
            firmado("INF-2", "CITA-RX", "SOL-RX", "PAC-1", 2, 3);
            // Ejecutar
            ResultadoProcesamientoAvisos resultado = procesar();
            // Comprobar
            assertEquals(List.of("AVISO-INF-2"), ids(resultado.avisosEnviados()));
        }

        @Test
        @DisplayName("un borrador de corrección no tapa la versión firmada")
        void borradorDeCorreccion() {
            // Preparar
            firmado("INF-1", "CITA-RX", "SOL-RX", "PAC-1", 1, 5);
            informes.guardar(informes.buscarPorId("INF-1").orElseThrow().nuevaVersion("INF-2", "MED-1", AHORA));
            // Ejecutar
            ResultadoProcesamientoAvisos resultado = procesar();
            // Comprobar
            assertEquals(List.of("AVISO-INF-1"), ids(resultado.avisosEnviados()));
        }

        @Test
        @DisplayName("los avisos de una pasada se envían en el orden en que se firmaron los informes")
        void ordenDeFirma() {
            // Preparar
            firmado("INF-B", "CITA-ECO", "SOL-ECO", "PAC-1", 1, 1);
            firmado("INF-A", "CITA-RX", "SOL-RX", "PAC-1", 1, 3);
            firmado("INF-C", "CITA-MAMO", "SOL-MAMO", "PAC-2", 1, 2);
            // Ejecutar
            ResultadoProcesamientoAvisos resultado = procesar();
            // Comprobar
            assertEquals(List.of("AVISO-INF-A", "AVISO-INF-C", "AVISO-INF-B"), ids(resultado.avisosEnviados()));
        }

        @ParameterizedTest(name = "{0} con teléfono ''{1}'' y correo ''{2}'': avisado = {3}")
        @CsvSource({
                "APP_MOVIL, '', '', true",
                "CORREO_ELECTRONICO, '', '', false",
                "CORREO_ELECTRONICO, '', b@example.org, true",
                "SMS, '', '', false",
                "SMS, 600000009, '', true"})
        @DisplayName("solo se avisa por correo o SMS si el paciente tiene ese dato de contacto")
        void contactoPorCanal(CanalNotificacion canal, String telefono, String correo, boolean avisado) {
            // Preparar
            paciente("PAC-3", telefono, correo);
            solicitud("SOL-3", "PAC-3", "RX-TORAX");
            firmado("INF-3", "CITA-3", "SOL-3", "PAC-3", 1, 1);
            // Ejecutar
            ResultadoProcesamientoAvisos resultado = servicio.procesarInformesDisponibles(canal);
            // Comprobar
            assertAll(
                    () -> assertEquals(avisado ? 1 : 0, resultado.avisosEnviados().size()),
                    () -> assertEquals(avisado ? 0 : 1, resultado.noAvisados()));
        }

        @Test
        @DisplayName("un informe de un paciente sin ficha no se avisa y cuenta como no avisado")
        void pacienteSinFicha() {
            // Preparar
            firmado("INF-1", "CITA-X", "SOL-X", "PAC-NO", 1, 1);
            // Ejecutar
            ResultadoProcesamientoAvisos resultado = procesar();
            // Comprobar
            assertAll(
                    () -> assertTrue(resultado.avisosEnviados().isEmpty()),
                    () -> assertEquals(1, resultado.noAvisados()));
        }

        @Test
        @DisplayName("si el envío falla no se guarda el aviso y se vuelve a intentar en la siguiente pasada")
        void envioRechazado() {
            // Preparar
            firmado("INF-1", "CITA-RX", "SOL-RX", "PAC-1", 1, 1);
            envio.rechazar = true;
            // Ejecutar
            ResultadoProcesamientoAvisos fallida = procesar();
            envio.rechazar = false;
            ResultadoProcesamientoAvisos reintento = procesar();
            // Comprobar
            assertAll(
                    () -> assertEquals(1, fallida.noAvisados()),
                    () -> assertTrue(fallida.avisosEnviados().isEmpty()),
                    () -> assertEquals(List.of("AVISO-INF-1"), ids(reintento.avisosEnviados())));
        }

        @Test
        @DisplayName("el canal es obligatorio")
        void canalObligatorio() {
            // Ejecutar
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> servicio.procesarInformesDisponibles(null));
            // Comprobar
            assertEquals(AvisosInformesServiceImpl.CANAL_OBLIGATORIO, e.getMessage());
        }
    }

    @Nested
    @DisplayName("CA2 - El paciente accede al informe desde la notificación")
    class AccederDesdeElAviso {

        @Test
        @DisplayName("cada aviso trae la cita de la prueba para abrir su detalle en el CU07, el más reciente primero")
        void consultar() {
            // Preparar
            firmado("INF-1", "CITA-RX", "SOL-RX", "PAC-1", 1, 3);
            procesar();
            Clock despues = Clock.offset(RELOJ, java.time.Duration.ofHours(1));
            IAvisosInformesService masTarde = FabricaAvisosInformes.crear(informes, solicitudes,
                    CatalogoPruebasEnMemoria.conDatosDeEjemplo(), pacientes, avisos, envio, despues);
            firmado("INF-2", "CITA-ECO", "SOL-ECO", "PAC-1", 1, 1);
            masTarde.procesarInformesDisponibles(CanalNotificacion.APP_MOVIL);
            // Ejecutar
            List<ResultadoAvisoInforme> lista = servicio.consultarAvisos("PAC-1");
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("AVISO-INF-2", "AVISO-INF-1"), ids(lista)),
                    () -> assertEquals("CITA-ECO", lista.get(0).idCita()),
                    () -> assertEquals("Ecografía abdominal", lista.get(0).nombrePrueba()));
        }

        @Test
        @DisplayName("si no se conoce el tipo de prueba se muestra un nombre genérico")
        void pruebaSinTipo() {
            // Preparar
            firmado("INF-1", "CITA-X", "SOL-NO", "PAC-1", 1, 1);
            procesar();
            // Ejecutar
            ResultadoAvisoInforme aviso = servicio.consultarAvisos("PAC-1").get(0);
            // Comprobar
            assertEquals(AvisosInformesServiceImpl.PRUEBA_SIN_TIPO, aviso.nombrePrueba());
        }

        @Test
        @DisplayName("el paciente no ve los avisos de otro paciente y sin avisos recibe una lista vacía")
        void soloLosSuyos() {
            // Preparar
            firmado("INF-1", "CITA-MAMO", "SOL-MAMO", "PAC-2", 1, 1);
            procesar();
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(servicio.consultarAvisos("PAC-1").isEmpty()),
                    () -> assertEquals(1, servicio.consultarAvisos("PAC-2").size()));
        }

        @Test
        @DisplayName("consultar los avisos no los marca como leídos")
        void consultarSoloLee() {
            // Preparar
            firmado("INF-1", "CITA-RX", "SOL-RX", "PAC-1", 1, 1);
            procesar();
            // Ejecutar
            servicio.consultarAvisos("PAC-1");
            // Comprobar
            assertEquals(EstadoNotificacion.ENVIADA, avisos.buscarPorId("AVISO-INF-1").orElseThrow().estado());
        }

        @ParameterizedTest(name = "paciente ''{0}''")
        @CsvSource(value = {"NULL", "''", "'   '", "PAC-NO", "MED-1"}, nullValues = "NULL")
        @DisplayName("quien no es un paciente identificado no puede consultar avisos")
        void sinPermiso(String idPaciente) {
            // Ejecutar
            SecurityException e = assertThrows(SecurityException.class, () -> servicio.consultarAvisos(idPaciente));
            // Comprobar
            assertEquals(AvisosInformesServiceImpl.SOLO_PACIENTES, e.getMessage());
        }
    }

    @Nested
    @DisplayName("CA3 - La disponibilidad del informe se actualiza en el estado correspondiente")
    class EstadoDelAviso {

        @BeforeEach
        void avisoEnviado() {
            firmado("INF-1", "CITA-RX", "SOL-RX", "PAC-1", 1, 1);
            procesar();
        }

        @Test
        @DisplayName("marcar el aviso como leído lo guarda como LEIDA")
        void marcarLeido() {
            // Ejecutar
            ResultadoAvisoInforme aviso = servicio.marcarComoLeido("PAC-1", " AVISO-INF-1 ");
            // Comprobar
            assertAll(
                    () -> assertTrue(aviso.leido()),
                    () -> assertEquals(EstadoNotificacion.LEIDA,
                            avisos.buscarPorId("AVISO-INF-1").orElseThrow().estado()),
                    () -> assertTrue(servicio.consultarAvisos("PAC-1").get(0).leido()));
        }

        @Test
        @DisplayName("marcar dos veces el mismo aviso no falla y lo deja leído")
        void idempotente() {
            // Preparar
            servicio.marcarComoLeido("PAC-1", "AVISO-INF-1");
            // Ejecutar
            ResultadoAvisoInforme otraVez = servicio.marcarComoLeido("PAC-1", "AVISO-INF-1");
            // Comprobar
            assertTrue(otraVez.leido());
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(value = {
                "sin paciente|NULL|AVISO-INF-1|seguridad|" + AvisosInformesServiceImpl.SOLO_PACIENTES,
                "paciente inexistente|PAC-NO|AVISO-INF-1|seguridad|" + AvisosInformesServiceImpl.SOLO_PACIENTES,
                "aviso nulo|PAC-1|NULL|argumento|" + AvisosInformesServiceImpl.AVISO_OBLIGATORIO,
                "aviso vacío|PAC-1||argumento|" + AvisosInformesServiceImpl.AVISO_OBLIGATORIO,
                "aviso en blanco|PAC-1|   |argumento|" + AvisosInformesServiceImpl.AVISO_OBLIGATORIO,
                "aviso inexistente|PAC-1|AVISO-NO|seguridad|" + AvisosInformesServiceImpl.AVISO_NO_ENCONTRADO,
                "aviso de otro paciente|PAC-2|AVISO-INF-1|seguridad|" + AvisosInformesServiceImpl.AVISO_NO_ENCONTRADO},
                delimiter = '|', nullValues = "NULL", emptyValue = "", ignoreLeadingAndTrailingWhitespace = false)
        @DisplayName("errores al marcar un aviso como leído")
        void errores(String caso, String idPaciente, String idAviso, String tipo, String mensaje) {
            // Ejecutar
            Executable marcar = () -> servicio.marcarComoLeido(idPaciente, idAviso);
            RuntimeException e = tipo.equals("seguridad")
                    ? assertThrows(SecurityException.class, marcar)
                    : assertThrows(IllegalArgumentException.class, marcar);
            // Comprobar
            assertAll(
                    () -> assertEquals(mensaje, e.getMessage()),
                    () -> assertEquals(EstadoNotificacion.ENVIADA,
                            avisos.buscarPorId("AVISO-INF-1").orElseThrow().estado()));
        }
    }
}

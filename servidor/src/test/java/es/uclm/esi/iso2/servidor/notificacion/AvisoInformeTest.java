package es.uclm.esi.iso2.servidor.notificacion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/** Tests del aviso de informe disponible, su repositorio y su envío simulado (CU06, D-49). */
@DisplayName("CU06 - Modelo del aviso de informe disponible, repositorio y envío simulado")
class AvisoInformeTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 10, 9, 0);

    private static AvisoInforme aviso(String idInforme, String idPaciente, int version, LocalDateTime fecha) {
        return AvisoInforme.enviado(idInforme, "CITA-1", "SOL-1", idPaciente, version, CanalNotificacion.APP_MOVIL,
                fecha);
    }

    @Nested
    @DisplayName("Creación del aviso")
    class Creacion {

        @Test
        @DisplayName("un aviso recién enviado tiene el identificador determinista y está ENVIADA")
        void enviado() {
            // Ejecutar
            AvisoInforme aviso = aviso("INF-1", "PAC-1", 1, FECHA);
            // Comprobar
            assertAll(
                    () -> assertEquals("AVISO-INF-1", aviso.idAviso()),
                    () -> assertEquals(EstadoNotificacion.ENVIADA, aviso.estado()),
                    () -> assertFalse(aviso.esActualizacion()),
                    () -> assertEquals(FECHA, aviso.fechaEnvio()));
        }

        @ParameterizedTest(name = "versión {0}: actualización = {1}")
        @CsvSource({"1, false", "2, true", "7, true"})
        @DisplayName("solo es una actualización a partir de la versión 2 (valor límite)")
        void actualizacion(int version, boolean actualizacion) {
            assertEquals(actualizacion, aviso("INF-1", "PAC-1", version, FECHA).esActualizacion());
        }

        @ParameterizedTest(name = "versión {0}")
        @CsvSource({"0", "-1"})
        @DisplayName("una versión menor que 1 se rechaza (valor límite)")
        void versionNoValida(int version) {
            // Ejecutar
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> aviso("INF-1", "PAC-1", version, FECHA));
            // Comprobar
            assertEquals("La versión del informe debe ser 1 o mayor", e.getMessage());
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"PROGRAMADA", "CANCELADA"})
        @DisplayName("un aviso no puede estar programado ni cancelado: se crea ya enviado")
        void estadoNoValido(EstadoNotificacion estado) {
            // Ejecutar
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> new AvisoInforme("AVISO-INF-1", "INF-1", "CITA-1", "SOL-1", "PAC-1", 1,
                            CanalNotificacion.SMS, estado, FECHA));
            // Comprobar
            assertEquals("Un aviso de informe solo puede estar enviado o leído", e.getMessage());
        }

        @ParameterizedTest(name = "falta {0}")
        @CsvSource({
                "aviso, El identificador del aviso es obligatorio",
                "informe, El informe del aviso es obligatorio",
                "cita, La cita del aviso es obligatoria",
                "solicitud, La solicitud del aviso es obligatoria",
                "paciente, El paciente del aviso es obligatorio",
                "canal, El canal del aviso es obligatorio",
                "estado, El estado del aviso es obligatorio",
                "fecha, La fecha de envío del aviso es obligatoria"})
        @DisplayName("todos los datos son obligatorios")
        void obligatorios(String falta, String mensaje) {
            // Ejecutar
            NullPointerException e = assertThrows(NullPointerException.class, () -> new AvisoInforme(
                    falta.equals("aviso") ? null : "AVISO-INF-1",
                    falta.equals("informe") ? null : "INF-1",
                    falta.equals("cita") ? null : "CITA-1",
                    falta.equals("solicitud") ? null : "SOL-1",
                    falta.equals("paciente") ? null : "PAC-1", 1,
                    falta.equals("canal") ? null : CanalNotificacion.APP_MOVIL,
                    falta.equals("estado") ? null : EstadoNotificacion.ENVIADA,
                    falta.equals("fecha") ? null : FECHA));
            // Comprobar
            assertEquals(mensaje, e.getMessage());
        }
    }

    @Nested
    @DisplayName("Texto y lectura")
    class TextoYLectura {

        @Test
        @DisplayName("el texto que se envía no lleva datos clínicos y distingue informe nuevo de actualizado")
        void texto() {
            // Ejecutar
            String nuevo = aviso("INF-1", "PAC-1", 1, FECHA).texto();
            String actualizado = aviso("INF-2", "PAC-1", 2, FECHA).texto();
            // Comprobar
            assertAll(
                    () -> assertTrue(nuevo.startsWith("Tiene un nuevo informe disponible")),
                    () -> assertTrue(actualizado.startsWith("Se ha actualizado uno de sus informes")),
                    () -> assertFalse(nuevo.contains("INF-1")),
                    () -> assertFalse(nuevo.contains("CITA-1")));
        }

        @Test
        @DisplayName("marcar como leído cambia solo el estado y no modifica el aviso original")
        void marcarLeido() {
            // Preparar
            AvisoInforme aviso = aviso("INF-1", "PAC-1", 2, FECHA);
            // Ejecutar
            AvisoInforme leido = aviso.marcarLeido();
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoNotificacion.LEIDA, leido.estado()),
                    () -> assertEquals(aviso.idAviso(), leido.idAviso()),
                    () -> assertEquals(aviso.fechaEnvio(), leido.fechaEnvio()),
                    () -> assertEquals(EstadoNotificacion.ENVIADA, aviso.estado()));
        }
    }

    @Nested
    @DisplayName("Repositorio en memoria")
    class Repositorio {

        @Test
        @DisplayName("guardarSiNuevo no duplica y guardar sustituye")
        void guardarSiNuevo() {
            // Preparar
            AvisoInformeRepositoryEnMemoria repositorio = new AvisoInformeRepositoryEnMemoria();
            AvisoInforme aviso = aviso("INF-1", "PAC-1", 1, FECHA);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(repositorio.guardarSiNuevo(aviso)),
                    () -> assertFalse(repositorio.guardarSiNuevo(aviso)));
            repositorio.guardar(aviso.marcarLeido());
            assertEquals(EstadoNotificacion.LEIDA, repositorio.buscarPorId("AVISO-INF-1").orElseThrow().estado());
        }

        @Test
        @DisplayName("los avisos de un paciente salen del más reciente al más antiguo y sin los de otros")
        void porPaciente() {
            // Preparar
            AvisoInformeRepositoryEnMemoria repositorio = new AvisoInformeRepositoryEnMemoria();
            repositorio.guardarSiNuevo(aviso("INF-1", "PAC-1", 1, FECHA));
            repositorio.guardarSiNuevo(aviso("INF-2", "PAC-1", 1, FECHA.plusDays(1)));
            repositorio.guardarSiNuevo(aviso("INF-3", "PAC-2", 1, FECHA.plusDays(2)));
            // Ejecutar y comprobar
            assertEquals(List.of("AVISO-INF-2", "AVISO-INF-1"),
                    repositorio.buscarPorPaciente("PAC-1").stream().map(AvisoInforme::idAviso).toList());
        }

        @Test
        @DisplayName("buscar con null no encuentra nada y guardar null se rechaza")
        void nulos() {
            AvisoInformeRepositoryEnMemoria repositorio = new AvisoInformeRepositoryEnMemoria();
            assertAll(
                    () -> assertTrue(repositorio.buscarPorId(null).isEmpty()),
                    () -> assertTrue(repositorio.buscarPorPaciente(null).isEmpty()),
                    () -> assertThrows(NullPointerException.class, () -> repositorio.guardar(null)),
                    () -> assertThrows(NullPointerException.class, () -> repositorio.guardarSiNuevo(null)));
        }
    }

    @Nested
    @DisplayName("Envío simulado")
    class Envio {

        @ParameterizedTest(name = "{0} va a {1}")
        @CsvSource({"APP_MOVIL, PAC-1", "CORREO_ELECTRONICO, ana@example.org", "SMS, 600000001"})
        @DisplayName("cada canal usa su dirección")
        void direccion(CanalNotificacion canal, String direccion) {
            // Preparar
            EnvioAvisosInformeSimulado envio = new EnvioAvisosInformeSimulado();
            FichaPaciente ficha = new FichaPaciente("PAC-1", new DocumentoIdentidad("00000000T"), "Ana", "Uno",
                    LocalDate.of(1980, 1, 1), "600000001", "ana@example.org");
            AvisoInforme aviso = AvisoInforme.enviado("INF-1", "CITA-1", "SOL-1", "PAC-1", 1, canal, FECHA);
            // Ejecutar
            envio.enviar(aviso, ficha);
            // Comprobar
            assertEquals(List.of(new EnvioAvisosInformeSimulado.EnvioRealizado(aviso, direccion)), envio.envios());
        }

        @Test
        @DisplayName("el aviso y el destinatario son obligatorios")
        void obligatorios() {
            EnvioAvisosInformeSimulado envio = new EnvioAvisosInformeSimulado();
            NullPointerException e = assertThrows(NullPointerException.class, () -> envio.enviar(null, null));
            assertEquals("El aviso es obligatorio", e.getMessage());
        }
    }
}

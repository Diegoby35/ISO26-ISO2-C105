package es.uclm.esi.iso2.cliente.web.paciente.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.cliente.web.paciente.informes.RespuestaAvisosInformes.TipoError;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.paciente.informes.IAvisosInformesService;
import es.uclm.esi.iso2.servidor.paciente.informes.ResultadoAvisoInforme;
import es.uclm.esi.iso2.servidor.paciente.informes.ResultadoProcesamientoAvisos;

@DisplayName("CU06 cliente - Controlador de los avisos de informes disponibles")
class AvisosInformesControladorTest {

    static final ResultadoAvisoInforme AVISO = new ResultadoAvisoInforme("AVISO-INF-1", "INF-1", "CITA-1", "PAC-1",
            "Radiografía de tórax", 1, false, CanalNotificacion.APP_MOVIL, LocalDateTime.of(2026, 12, 10, 9, 0), false);

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IAvisosInformesService {
        String pacienteConsultado;
        String pacienteMarcado;
        String avisoMarcado;
        RuntimeException alConsultar;
        RuntimeException alMarcar;

        @Override
        public ResultadoProcesamientoAvisos procesarInformesDisponibles(CanalNotificacion canal) {
            throw new UnsupportedOperationException("El cliente no procesa avisos");
        }

        @Override
        public List<ResultadoAvisoInforme> consultarAvisos(String idPaciente) {
            pacienteConsultado = idPaciente;
            if (alConsultar != null) {
                throw alConsultar;
            }
            return List.of(AVISO);
        }

        @Override
        public ResultadoAvisoInforme marcarComoLeido(String idPaciente, String idAviso) {
            pacienteMarcado = idPaciente;
            avisoMarcado = idAviso;
            if (alMarcar != null) {
                throw alMarcar;
            }
            return AVISO;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final AvisosInformesControlador controlador = new AvisosInformesControlador(servicio);

    private static RuntimeException excepcion(String tipo, String mensaje) {
        return switch (tipo) {
            case "seguridad" -> new SecurityException(mensaje);
            case "argumento" -> new IllegalArgumentException(mensaje);
            default -> new IllegalStateException(mensaje);
        };
    }

    @Test
    @DisplayName("el servicio es obligatorio")
    void servicioObligatorio() {
        NullPointerException e = assertThrows(NullPointerException.class, () -> new AvisosInformesControlador(null));
        assertEquals("El servicio de avisos de informes es obligatorio", e.getMessage());
    }

    @Nested
    @DisplayName("Consultar los avisos")
    class Consultar {

        @ParameterizedTest(name = "''{0}'' llega como ''{1}''")
        @CsvSource(value = {"PAC-1,PAC-1", "'  PAC-1 ',PAC-1", "'',NULL", "'   ',NULL", "NULL,NULL"},
                nullValues = "NULL", ignoreLeadingAndTrailingWhitespace = false)
        @DisplayName("pasa el paciente limpio al servidor y, si está vacío, null (lo rechaza el servidor)")
        void conversion(String entrada, String esperado) {
            // Ejecutar
            RespuestaAvisosInformes respuesta = controlador.consultarAvisos(entrada);
            // Comprobar
            assertAll(
                    () -> assertEquals(esperado, servicio.pacienteConsultado),
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertEquals(List.of(AVISO), respuesta.avisos()));
        }

        @ParameterizedTest(name = "{0} -> {1}")
        @CsvSource({"seguridad, PERMISOS", "argumento, VALIDACION", "estado, CONFLICTO"})
        @DisplayName("traduce cada excepción del servidor a su tipo de error")
        void errores(String excepcion, TipoError tipo) {
            // Preparar
            servicio.alConsultar = excepcion(excepcion, "mensaje del servidor");
            // Ejecutar
            RespuestaAvisosInformes respuesta = controlador.consultarAvisos("PAC-1");
            // Comprobar
            assertAll(
                    () -> assertEquals(tipo, respuesta.error()),
                    () -> assertEquals("mensaje del servidor", respuesta.mensajeError()),
                    () -> assertNull(respuesta.avisos()));
        }
    }

    @Nested
    @DisplayName("Marcar un aviso como leído")
    class Marcar {

        @Test
        @DisplayName("pasa los datos limpios y vuelve a leer los avisos con un mensaje de éxito")
        void marcar() {
            // Ejecutar
            RespuestaAvisosInformes respuesta = controlador.marcarComoLeido(" PAC-1 ", " AVISO-INF-1 ");
            // Comprobar
            assertAll(
                    () -> assertEquals("PAC-1", servicio.pacienteMarcado),
                    () -> assertEquals("AVISO-INF-1", servicio.avisoMarcado),
                    () -> assertEquals("PAC-1", servicio.pacienteConsultado),
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertEquals(AvisosInformesControlador.MARCADO_COMO_LEIDO, respuesta.mensajeExito()),
                    () -> assertEquals(List.of(AVISO), respuesta.avisos()));
        }

        @Test
        @DisplayName("un aviso vacío llega como null al servidor")
        void avisoVacio() {
            controlador.marcarComoLeido("PAC-1", "  ");
            assertNull(servicio.avisoMarcado);
        }

        @ParameterizedTest(name = "{0} -> {1}")
        @CsvSource({"seguridad, PERMISOS", "argumento, VALIDACION", "estado, CONFLICTO"})
        @DisplayName("si falla, trae el error y los avisos del paciente")
        void errorConAvisos(String excepcion, TipoError tipo) {
            // Preparar
            servicio.alMarcar = excepcion(excepcion, "El aviso no existe o no es suyo.");
            // Ejecutar
            RespuestaAvisosInformes respuesta = controlador.marcarComoLeido("PAC-1", "AVISO-X");
            // Comprobar
            assertAll(
                    () -> assertEquals(tipo, respuesta.error()),
                    () -> assertEquals("El aviso no existe o no es suyo.", respuesta.mensajeError()),
                    () -> assertEquals(List.of(AVISO), respuesta.avisos()),
                    () -> assertNull(respuesta.mensajeExito()));
        }

        @Test
        @DisplayName("si tampoco se pueden leer los avisos, trae solo el error de la acción")
        void errorSinAvisos() {
            // Preparar
            servicio.alMarcar = new SecurityException("Solo pacientes");
            servicio.alConsultar = new SecurityException("Solo pacientes");
            // Ejecutar
            RespuestaAvisosInformes respuesta = controlador.marcarComoLeido("MED-1", "AVISO-X");
            // Comprobar
            assertAll(
                    () -> assertEquals(TipoError.PERMISOS, respuesta.error()),
                    () -> assertNull(respuesta.avisos()));
        }
    }

    @Test
    @DisplayName("un error sin mensaje se muestra con un mensaje vacío")
    void errorSinMensaje() {
        assertEquals("", RespuestaAvisosInformes.error(TipoError.CONFLICTO, null).mensajeError());
    }
}

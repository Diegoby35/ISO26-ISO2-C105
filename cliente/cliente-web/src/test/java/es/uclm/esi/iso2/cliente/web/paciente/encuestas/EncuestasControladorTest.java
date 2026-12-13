package es.uclm.esi.iso2.cliente.web.paciente.encuestas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.paciente.encuestas.RespuestaEncuestas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.encuestas.DatosEncuesta;
import es.uclm.esi.iso2.servidor.paciente.encuestas.IEncuestaSatisfaccionService;
import es.uclm.esi.iso2.servidor.paciente.encuestas.PruebaEncuesta;
import es.uclm.esi.iso2.servidor.paciente.encuestas.ResultadoEncuestas;
import es.uclm.esi.iso2.servidor.paciente.encuestas.ResultadoRespuestaEncuesta;

/** Tests del controlador del CU09 con un doble del servicio escrito a mano (sin Mockito). */
@DisplayName("CU09 cliente - Controlador de las encuestas de satisfacción")
class EncuestasControladorTest {

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements IEncuestaSatisfaccionService {
        String ultimoPaciente;
        DatosEncuesta ultimosDatos;
        RuntimeException error;
        final ResultadoEncuestas encuestas = new ResultadoEncuestas("PAC-3", List.of());
        final ResultadoRespuestaEncuesta respuesta = new ResultadoRespuestaEncuesta(new PruebaEncuesta("P-1",
                "Mamografía", LocalDateTime.of(2026, 12, 10, 13, 30), 5, null, LocalDateTime.of(2026, 12, 13, 10, 0)),
                "Gracias");

        @Override
        public ResultadoEncuestas consultarEncuestas(String idPaciente) {
            ultimoPaciente = idPaciente;
            if (error != null) {
                throw error;
            }
            return encuestas;
        }

        @Override
        public ResultadoRespuestaEncuesta responder(String idPaciente, DatosEncuesta datos) {
            ultimoPaciente = idPaciente;
            ultimosDatos = datos;
            if (error != null) {
                throw error;
            }
            return respuesta;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final EncuestasControlador controlador = new EncuestasControlador(servicio);

    @Nested
    @DisplayName("CA1 y CA2 - Consultar y valorar")
    class Valorar {

        @Test
        @DisplayName("CE: consulta las pruebas del paciente sin espacios alrededor")
        void consulta() {
            // Ejecutar
            RespuestaEncuestas respuesta = controlador.consultarEncuestas(" PAC-3 ");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(servicio.encuestas, respuesta.encuestas()),
                    () -> assertNull(respuesta.respuesta()),
                    () -> assertEquals("PAC-3", servicio.ultimoPaciente));
        }

        @Test
        @DisplayName("CE: convierte la puntuación en número y limpia la prueba y el comentario")
        void responde() {
            // Ejecutar
            RespuestaEncuestas respuesta = controlador.responder("PAC-3", " P-1 ", " 4 ", "  Bien  ");
            // Comprobar
            assertAll(
                    () -> assertSame(servicio.respuesta, respuesta.respuesta()),
                    () -> assertNull(respuesta.encuestas()),
                    () -> assertEquals(new DatosEncuesta("P-1", 4, "Bien"), servicio.ultimosDatos));
        }

        @Test
        @DisplayName("ERR: una puntuación vacía o que no es un número, y un comentario vacío, se envían como null")
        void textosNoValidos() {
            // Ejecutar
            controlador.responder(null, "P-1", "cinco", " ");
            DatosEncuesta noNumero = servicio.ultimosDatos;
            String paciente = servicio.ultimoPaciente;
            controlador.consultarEncuestas(null);
            controlador.responder("PAC-3", null, null, null);
            // Comprobar
            assertAll(
                    () -> assertNull(paciente),
                    () -> assertEquals(new DatosEncuesta("P-1", null, null), noNumero),
                    () -> assertEquals(new DatosEncuesta(null, null, null), servicio.ultimosDatos));
        }
    }

    @Nested
    @DisplayName("Errores del servidor")
    class Errores {

        @Test
        @DisplayName("ERR: traduce permisos, validación y conflicto a su tipo de error con el mensaje")
        void traduceErrores() {
            // Preparar y ejecutar
            servicio.error = new SecurityException("Sin permiso");
            RespuestaEncuestas permisos = controlador.consultarEncuestas("MED-1");
            servicio.error = new IllegalArgumentException("Puntúe");
            RespuestaEncuestas validacion = controlador.responder("PAC-3", "P-1", "9", null);
            servicio.error = new IllegalStateException("Ya valorada");
            RespuestaEncuestas conflicto = controlador.responder("PAC-3", "P-1", "3", null);
            // Comprobar
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                    () -> assertEquals("Sin permiso", permisos.mensajeError()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.error()),
                    () -> assertEquals("Ya valorada", conflicto.mensajeError()));
        }

        @Test
        @DisplayName("ERR: un error sin mensaje se muestra vacío y el controlador exige el servicio")
        void obligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("", RespuestaEncuestas.error(TipoError.CONFLICTO, null).mensajeError()),
                    () -> assertThrows(NullPointerException.class, () -> new EncuestasControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaEncuestas.conEncuestas(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaEncuestas.conRespuesta(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaEncuestas.error(null, "x")));
        }
    }
}

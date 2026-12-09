package es.uclm.esi.iso2.cliente.web.paciente.confirmaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.paciente.confirmaciones.RespuestaConfirmacionCitas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.IConfirmacionCitasService;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ResultadoAgendaConfirmaciones;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ResultadoConfirmacion;

/** Tests del controlador del CU02 con un doble del servicio escrito a mano (sin Mockito). */
@DisplayName("CU02 cliente - Controlador de la confirmación de citas")
class ConfirmacionCitasControladorTest {

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements IConfirmacionCitasService {
        String ultimoPaciente;
        List<String> ultimasCitas;
        RuntimeException error;
        final ResultadoAgendaConfirmaciones agenda = new ResultadoAgendaConfirmaciones("PAC-3", List.of());
        final ResultadoConfirmacion confirmacion = new ResultadoConfirmacion(List.of(), agenda, "Hecho");

        @Override
        public ResultadoAgendaConfirmaciones consultarAgenda(String idPaciente) {
            ultimoPaciente = idPaciente;
            if (error != null) {
                throw error;
            }
            return agenda;
        }

        @Override
        public ResultadoConfirmacion confirmar(String idPaciente, List<String> idsCitas) {
            ultimoPaciente = idPaciente;
            ultimasCitas = idsCitas;
            if (error != null) {
                throw error;
            }
            return confirmacion;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final ConfirmacionCitasControlador controlador = new ConfirmacionCitasControlador(servicio);

    @Nested
    @DisplayName("CA1 - Confirmar desde la agenda")
    class Confirmar {

        @Test
        @DisplayName("CE: consulta la agenda del paciente, sin espacios alrededor")
        void agenda() {
            // Ejecutar
            RespuestaConfirmacionCitas respuesta = controlador.consultarAgenda("  PAC-3 ");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(servicio.agenda, respuesta.agenda()),
                    () -> assertNull(respuesta.confirmacion()),
                    () -> assertEquals("PAC-3", servicio.ultimoPaciente));
        }

        @Test
        @DisplayName("CE: pasa las citas elegidas al servidor y devuelve su resultado")
        void confirma() {
            // Ejecutar
            RespuestaConfirmacionCitas respuesta = controlador.confirmar("PAC-3", List.of("C-1", "C-2"));
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(servicio.confirmacion, respuesta.confirmacion()),
                    () -> assertNull(respuesta.agenda()),
                    () -> assertEquals(List.of("C-1", "C-2"), servicio.ultimasCitas));
        }

        @Test
        @DisplayName("VL: sin citas elegidas ni paciente, envía una lista vacía y null (decide el servidor)")
        void sinDatos() {
            // Ejecutar
            controlador.confirmar(" ", null);
            String pacienteConfirmar = servicio.ultimoPaciente;
            controlador.consultarAgenda(null);
            // Comprobar
            assertAll(
                    () -> assertNull(pacienteConfirmar),
                    () -> assertNull(servicio.ultimoPaciente),
                    () -> assertEquals(List.of(), servicio.ultimasCitas));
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
            RespuestaConfirmacionCitas permisos = controlador.consultarAgenda("MED-1");
            servicio.error = new IllegalArgumentException("Elija una");
            RespuestaConfirmacionCitas validacion = controlador.confirmar("PAC-3", List.of());
            servicio.error = new IllegalStateException("Ya confirmada");
            RespuestaConfirmacionCitas conflicto = controlador.confirmar("PAC-3", List.of("C-1"));
            // Comprobar
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                    () -> assertEquals("Sin permiso", permisos.mensajeError()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.error()),
                    () -> assertEquals("Ya confirmada", conflicto.mensajeError()));
        }

        @Test
        @DisplayName("ERR: un error sin mensaje se muestra vacío y el controlador exige el servicio")
        void sinMensajeYServicioObligatorio() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("", RespuestaConfirmacionCitas.error(TipoError.CONFLICTO, null).mensajeError()),
                    () -> assertThrows(NullPointerException.class, () -> new ConfirmacionCitasControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaConfirmacionCitas.conAgenda(null)),
                    () -> assertThrows(NullPointerException.class,
                            () -> RespuestaConfirmacionCitas.conConfirmacion(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaConfirmacionCitas.error(null, "x")));
        }
    }
}

package es.uclm.esi.iso2.cliente.web.administracion.cancelaciones;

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

import es.uclm.esi.iso2.cliente.web.administracion.cancelaciones.RespuestaCancelaciones.TipoError;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.DatosCancelacion;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ICancelacionCitasService;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCancelacion;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCitasPaciente;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;

@DisplayName("CU26 cliente - Controlador de la cancelación de citas")
class CancelacionesControladorTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 3, 9, 30);

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements ICancelacionCitasService {
        String usuario;
        String paciente;
        DatosCancelacion datos;
        RuntimeException error;
        final ResultadoCitasPaciente citas = new ResultadoCitasPaciente("PAC-2", List.of(), List.of());
        final ResultadoCancelacion cancelacion = new ResultadoCancelacion("CAN-1", "CITA-1", "PAC-2", FECHA,
                FECHA.minusDays(3), "ADMVO-1", OrigenCancelacion.ADMINISTRATIVO, "Motivo", "Cancelada");

        @Override
        public ResultadoCitasPaciente consultarCitasPaciente(String idAdministrativo, String idPaciente) {
            usuario = idAdministrativo;
            paciente = idPaciente;
            lanzarSiToca();
            return citas;
        }

        @Override
        public ResultadoCancelacion cancelarCita(String idAdministrativo, DatosCancelacion datos) {
            usuario = idAdministrativo;
            this.datos = datos;
            lanzarSiToca();
            return cancelacion;
        }

        private void lanzarSiToca() {
            if (error != null) {
                throw error;
            }
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final CancelacionesControlador controlador = new CancelacionesControlador(servicio);

    @Nested
    @DisplayName("Consulta de las citas de un paciente")
    class Consulta {

        @Test
        @DisplayName("CE: pasa el usuario y el paciente sin espacios y devuelve las citas")
        void consulta() {
            // Ejecutar
            RespuestaCancelaciones respuesta = controlador.consultar("ADMVO-1", " PAC-2 ");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(servicio.citas, respuesta.citas()),
                    () -> assertEquals("ADMVO-1", servicio.usuario),
                    () -> assertEquals("PAC-2", servicio.paciente));
        }

        @Test
        @DisplayName("VL: un paciente vacío llega al servidor como null, que es quien decide")
        void pacienteVacio() {
            // Ejecutar
            controlador.consultar("ADMVO-1", "   ");
            // Comprobar
            assertNull(servicio.paciente);
        }
    }

    @Nested
    @DisplayName("Cancelación de una cita")
    class Cancelacion {

        @Test
        @DisplayName("CE: convierte el formulario en DatosCancelacion y devuelve la cancelación")
        void cancela() {
            // Ejecutar
            RespuestaCancelaciones respuesta = controlador.cancelar("ADMVO-1", " CITA-1 ", " El paciente no puede ");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(servicio.cancelacion, respuesta.cancelacion()),
                    () -> assertEquals(new DatosCancelacion("CITA-1", "El paciente no puede"), servicio.datos));
        }

        @Test
        @DisplayName("VL: los campos vacíos o nulos llegan como null")
        void camposVacios() {
            // Ejecutar
            controlador.cancelar("ADMVO-1", "", null);
            // Comprobar
            assertEquals(new DatosCancelacion(null, null), servicio.datos);
        }
    }

    @Nested
    @DisplayName("Traducción de errores del servidor")
    class Errores {

        @Test
        @DisplayName("ERR: cada excepción estándar se convierte en su TipoError con el mensaje del servidor")
        void traduceExcepciones() {
            // Ejecutar y comprobar
            servicio.error = new SecurityException("Sin permiso");
            RespuestaCancelaciones permisos = controlador.cancelar("MED-1", "CITA-1", "M");
            servicio.error = new IllegalArgumentException("Falta el motivo");
            RespuestaCancelaciones validacion = controlador.cancelar("ADMVO-1", "CITA-1", null);
            servicio.error = new IllegalStateException("Ya cancelada");
            RespuestaCancelaciones conflicto = controlador.consultar("ADMVO-1", "PAC-2");
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                    () -> assertEquals("Sin permiso", permisos.mensajeError()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.error()));
        }

        @Test
        @DisplayName("ERR: el servicio es obligatorio y un error sin mensaje se muestra vacío")
        void obligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new CancelacionesControlador(null)),
                    () -> assertEquals("", RespuestaCancelaciones.error(TipoError.CONFLICTO, null).mensajeError()),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaCancelaciones.conCitas(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaCancelaciones.conCancelacion(null)));
        }
    }
}

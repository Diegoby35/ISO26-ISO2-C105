package es.uclm.esi.iso2.cliente.web.paciente.historial;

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.paciente.historial.RespuestaHistorialPruebas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.historial.IHistorialPruebasService;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoDetallePrueba;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoHistorialPruebas;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoPruebaRealizada;

@DisplayName("CU07 cliente - Controlador del historial de pruebas")
class HistorialPruebasControladorTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 20, 10, 15);

    /** Doble del servicio escrito a mano: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements IHistorialPruebasService {
        String ultimoPaciente;
        String ultimaCita;
        RuntimeException error;
        final ResultadoHistorialPruebas historial = new ResultadoHistorialPruebas("PAC-3", List.of(
                new ResultadoPruebaRealizada("CITA-1", "Radiografía de tórax", "RADIOGRAFIA", FECHA, true)));
        final ResultadoDetallePrueba detalle = new ResultadoDetallePrueba("CITA-1", "PAC-3", "Radiografía de tórax",
                "RADIOGRAFIA", FECHA, "INF-1", 1, FECHA, "H", "C", "R");

        @Override
        public ResultadoHistorialPruebas consultarHistorial(String idPaciente) {
            ultimoPaciente = idPaciente;
            if (error != null) {
                throw error;
            }
            return historial;
        }

        @Override
        public ResultadoDetallePrueba consultarPrueba(String idPaciente, String idCita) {
            ultimoPaciente = idPaciente;
            ultimaCita = idCita;
            if (error != null) {
                throw error;
            }
            return detalle;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final HistorialPruebasControlador controlador = new HistorialPruebasControlador(servicio);

    @Nested
    @DisplayName("Paso de datos al servicio")
    class Datos {

        @Test
        @DisplayName("CE: el historial pasa el paciente sin espacios y devuelve el resultado del servidor")
        void historial() {
            // Ejecutar
            RespuestaHistorialPruebas respuesta = controlador.consultarHistorial("  PAC-3 ");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(servicio.historial, respuesta.historial()),
                    () -> assertNull(respuesta.detalle()),
                    () -> assertEquals("PAC-3", servicio.ultimoPaciente));
        }

        @Test
        @DisplayName("CE: el detalle pasa paciente y prueba y devuelve el resultado del servidor")
        void detalle() {
            // Ejecutar
            RespuestaHistorialPruebas respuesta = controlador.consultarPrueba("PAC-3", " CITA-1 ");
            // Comprobar
            assertAll(
                    () -> assertSame(servicio.detalle, respuesta.detalle()),
                    () -> assertNull(respuesta.historial()),
                    () -> assertEquals("CITA-1", servicio.ultimaCita));
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("VL: los textos vacíos llegan al servidor como null, sin validarlos en el cliente")
        void vaciosANull(String texto) {
            // Ejecutar
            controlador.consultarPrueba(texto, texto);
            // Comprobar
            assertAll(
                    () -> assertNull(servicio.ultimoPaciente),
                    () -> assertNull(servicio.ultimaCita));
        }
    }

    @Nested
    @DisplayName("Traducción de las excepciones del servidor")
    class Errores {

        @Test
        @DisplayName("ERR: SecurityException es PERMISOS, IllegalArgumentException VALIDACION e IllegalStateException CONFLICTO")
        void traduccion() {
            // Ejecutar
            servicio.error = new SecurityException("Sin permiso");
            RespuestaHistorialPruebas permisos = controlador.consultarHistorial("MED-1");
            servicio.error = new IllegalArgumentException("Falta la prueba");
            RespuestaHistorialPruebas validacion = controlador.consultarPrueba("PAC-3", null);
            servicio.error = new IllegalStateException("No realizada");
            RespuestaHistorialPruebas conflicto = controlador.consultarPrueba("PAC-3", "CITA-4");
            // Comprobar
            assertAll(
                    () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                    () -> assertEquals("Sin permiso", permisos.mensajeError()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.error()),
                    () -> assertFalse(conflicto.esCorrecta()));
        }

        @Test
        @DisplayName("ERR: un error sin mensaje se muestra vacío y el controlador exige su servicio")
        void sinMensajeYSinServicio() {
            // Ejecutar
            servicio.error = new SecurityException();
            RespuestaHistorialPruebas respuesta = controlador.consultarHistorial("X");
            // Comprobar
            assertAll(
                    () -> assertEquals("", respuesta.mensajeError()),
                    () -> assertThrows(NullPointerException.class, () -> new HistorialPruebasControlador(null)));
        }
    }
}

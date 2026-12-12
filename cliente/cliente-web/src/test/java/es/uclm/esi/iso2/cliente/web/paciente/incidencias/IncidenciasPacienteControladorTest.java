package es.uclm.esi.iso2.cliente.web.paciente.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.paciente.incidencias.RespuestaIncidenciasPaciente.TipoError;
import es.uclm.esi.iso2.servidor.incidencia.EstadoIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.DatosIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.IComunicacionIncidenciasService;
import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciasPaciente;

/** Tests del controlador del CU08 (paciente) con un doble del servicio escrito a mano (sin Mockito). */
@DisplayName("CU08 cliente - Controlador de la comunicación de incidencias (paciente)")
class IncidenciasPacienteControladorTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 8, 12, 40);

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements IComunicacionIncidenciasService {
        String ultimoPaciente;
        DatosIncidenciaPaciente ultimosDatos;
        RuntimeException error;
        final ResultadoIncidenciasPaciente consulta = new ResultadoIncidenciasPaciente("PAC-3", List.of(), List.of(),
                "K");
        final ResultadoIncidenciaPaciente incidencia = new ResultadoIncidenciaPaciente("INCP-1", "C-1", FECHA,
                TipoIncidenciaPaciente.RETRASO, "D", FECHA.plusDays(1), EstadoIncidencia.ABIERTA, null, null, "Ok");

        @Override
        public ResultadoIncidenciasPaciente consultarIncidencias(String idPaciente) {
            ultimoPaciente = idPaciente;
            if (error != null) {
                throw error;
            }
            return consulta;
        }

        @Override
        public ResultadoIncidenciaPaciente comunicarIncidencia(String idPaciente, DatosIncidenciaPaciente datos) {
            ultimoPaciente = idPaciente;
            ultimosDatos = datos;
            if (error != null) {
                throw error;
            }
            return incidencia;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final IncidenciasPacienteControlador controlador = new IncidenciasPacienteControlador(servicio);

    @Test
    @DisplayName("ERR: el servicio es obligatorio")
    void servicioObligatorio() {
        // Ejecutar y comprobar
        assertThrows(NullPointerException.class, () -> new IncidenciasPacienteControlador(null));
    }

    @Nested
    @DisplayName("Llamadas al servicio")
    class Llamadas {

        @Test
        @DisplayName("CE: consultar pasa el paciente sin espacios y devuelve la consulta")
        void consultar() {
            // Ejecutar
            RespuestaIncidenciasPaciente respuesta = controlador.consultar("  PAC-3 ");
            // Comprobar
            assertAll(
                    () -> assertEquals("PAC-3", servicio.ultimoPaciente),
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(servicio.consulta, respuesta.consulta()),
                    () -> assertNull(respuesta.incidencia()));
        }

        @Test
        @DisplayName("CE: comunicar convierte el formulario en los datos del servicio (la descripción va tal cual)")
        void comunicar() {
            // Preparar
            FormularioIncidenciaPaciente formulario = FormularioIncidenciaPaciente.desde(Map.of("idCita", " C-1 ",
                    "tipo", "ATENCION", "descripcion", "  Me trataron mal ", "claveEnvio", " K1 "));
            // Ejecutar
            RespuestaIncidenciasPaciente respuesta = controlador.comunicar("PAC-3", formulario);
            // Comprobar
            assertAll(
                    () -> assertEquals(new DatosIncidenciaPaciente("C-1", TipoIncidenciaPaciente.ATENCION,
                            "  Me trataron mal ", "K1"), servicio.ultimosDatos),
                    () -> assertSame(servicio.incidencia, respuesta.incidencia()),
                    () -> assertNull(respuesta.consulta()));
        }

        @ParameterizedTest(name = "tipo «{0}»")
        @ValueSource(strings = {"", "  ", "retraso", "NO_EXISTE"})
        @DisplayName("ERR: un tipo vacío o que no está en el catálogo se envía como null para que decida el servidor")
        void tipoDesconocido(String tipo) {
            // Ejecutar
            controlador.comunicar("PAC-3", new FormularioIncidenciaPaciente("C-1", tipo, "D", "K"));
            // Comprobar
            assertNull(servicio.ultimosDatos.tipo());
        }

        @Test
        @DisplayName("ERR: los campos vacíos se envían como null")
        void camposVacios() {
            // Ejecutar
            controlador.comunicar(" ", FormularioIncidenciaPaciente.desde(Map.of()));
            // Comprobar
            assertAll(
                    () -> assertNull(servicio.ultimoPaciente),
                    () -> assertNull(servicio.ultimosDatos.idCita()),
                    () -> assertNull(servicio.ultimosDatos.claveEnvio()),
                    () -> assertEquals("", servicio.ultimosDatos.descripcion()));
        }
    }

    @Nested
    @DisplayName("Traducción de las excepciones del servidor")
    class Errores {

        @Test
        @DisplayName("ERR: SecurityException es PERMISOS, IllegalArgumentException es VALIDACION e IllegalStateException es CONFLICTO")
        void traduce() {
            // Preparar y ejecutar
            servicio.error = new SecurityException("sin permisos");
            RespuestaIncidenciasPaciente permisos = controlador.consultar("X");
            servicio.error = new IllegalArgumentException("faltan datos");
            RespuestaIncidenciasPaciente validacion = controlador.comunicar("PAC-3", FormularioIncidenciaPaciente.vacio("C"));
            servicio.error = new IllegalStateException("dos veces");
            RespuestaIncidenciasPaciente conflicto = controlador.comunicar("PAC-3", FormularioIncidenciaPaciente.vacio("C"));
            // Comprobar
            assertAll(
                    () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                    () -> assertEquals("sin permisos", permisos.mensajeError()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.error()),
                    () -> assertFalse(conflicto.esCorrecta()));
        }

        @Test
        @DisplayName("ERR: un mensaje nulo se convierte en texto vacío")
        void mensajeNulo() {
            // Ejecutar
            RespuestaIncidenciasPaciente respuesta = RespuestaIncidenciasPaciente.error(TipoError.CONFLICTO, null);
            // Comprobar
            assertEquals("", respuesta.mensajeError());
        }
    }
}

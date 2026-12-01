package es.uclm.esi.iso2.cliente.web.medico.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.medico.incidencias.RespuestaIncidencias.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.medico.incidencias.DatosIncidencia;
import es.uclm.esi.iso2.servidor.medico.incidencias.IRegistroIncidenciasService;
import es.uclm.esi.iso2.servidor.medico.incidencias.ResultadoIncidencias;

@DisplayName("CU21 cliente - Controlador del registro de incidencias")
class IncidenciasControladorTest {

    private static final ResultadoIncidencias PRUEBA = new ResultadoIncidencias("CITA-1", "SOL-1",
            LocalDateTime.of(2026, 11, 29, 9, 0), "SALA-1", "ECO-ABD", "Ecografía abdominal", EstadoCita.REALIZADA,
            true, null, List.of(), null, "K-2");

    /** Doble del servicio escrito a mano: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IRegistroIncidenciasService {
        private RuntimeException error;
        private String ultimoMedico;
        private String ultimaCita;
        private DatosIncidencia ultimosDatos;

        @Override
        public ResultadoIncidencias consultarPrueba(String idMedico, String idCita) {
            ultimoMedico = idMedico;
            ultimaCita = idCita;
            return responder();
        }

        @Override
        public ResultadoIncidencias registrarIncidencia(String idMedico, DatosIncidencia datos) {
            ultimoMedico = idMedico;
            ultimosDatos = datos;
            return responder();
        }

        private ResultadoIncidencias responder() {
            if (error != null) {
                throw error;
            }
            return PRUEBA;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final IncidenciasControlador controlador = new IncidenciasControlador(servicio);

    @Test
    @DisplayName("CE: ver la prueba pasa el médico y la cita y devuelve el resultado del servidor")
    void verPrueba() {
        // Ejecutar
        RespuestaIncidencias respuesta = controlador.verPrueba("MED-1", "CITA-1");
        // Comprobar
        assertAll(
                () -> assertTrue(respuesta.esCorrecta()),
                () -> assertSame(PRUEBA, respuesta.resultado()),
                () -> assertEquals("MED-1", servicio.ultimoMedico),
                () -> assertEquals("CITA-1", servicio.ultimaCita));
    }

    @Test
    @DisplayName("CE: registrar convierte el tipo y la gravedad y pasa la descripción tal cual")
    void registrar() {
        // Ejecutar
        RespuestaIncidencias respuesta = controlador.registrar(new FormularioIncidencia("MED-2", "CITA-1",
                " CLINICA ", "GRAVE", "  Reacción al contraste ", "K-1"));
        // Comprobar
        assertAll(
                () -> assertTrue(respuesta.esCorrecta()),
                () -> assertEquals("MED-2", servicio.ultimoMedico),
                () -> assertEquals(new DatosIncidencia("CITA-1", TipoIncidencia.CLINICA, GravedadIncidencia.GRAVE,
                        "  Reacción al contraste ", "K-1"), servicio.ultimosDatos));
    }

    @ParameterizedTest(name = "valor [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "OTRA", "tecnica"})
    @DisplayName("ERR: un tipo o una gravedad vacíos o no reconocidos se envían como null para que los rechace el servidor")
    void valoresNoReconocidos(String valor) {
        // Ejecutar
        controlador.registrar(new FormularioIncidencia("MED-1", "CITA-1", valor, valor, "Algo", "K-1"));
        // Comprobar
        assertAll(
                () -> assertNull(servicio.ultimosDatos.tipo()),
                () -> assertNull(servicio.ultimosDatos.gravedad()));
    }

    static Stream<Arguments> errores() {
        return Stream.of(
                Arguments.of(new SecurityException("sin permiso"), TipoError.PERMISOS),
                Arguments.of(new IllegalArgumentException("datos"), TipoError.VALIDACION),
                Arguments.of(new IllegalStateException("estado"), TipoError.CONFLICTO));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("errores")
    @DisplayName("ERR: cada excepción del servidor se traduce a su tipo de error, con su mensaje, al ver y al registrar")
    void traduceErrores(RuntimeException excepcion, TipoError tipo) {
        // Preparar
        servicio.error = excepcion;
        // Ejecutar
        RespuestaIncidencias ver = controlador.verPrueba("MED-1", "CITA-1");
        RespuestaIncidencias registrar = controlador.registrar(FormularioIncidencia.soloPrueba("MED-1", "CITA-1"));
        // Comprobar
        assertAll(
                () -> assertEquals(tipo, ver.tipoError()),
                () -> assertEquals(excepcion.getMessage(), ver.mensaje()),
                () -> assertEquals(tipo, registrar.tipoError()),
                () -> assertNull(registrar.resultado()));
    }

    @Test
    @DisplayName("ERR: el controlador necesita un servicio y una respuesta correcta necesita un resultado")
    void obligatorios() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new IncidenciasControlador(null)),
                () -> assertThrows(NullPointerException.class, () -> RespuestaIncidencias.correcta(null)),
                () -> assertThrows(NullPointerException.class, () -> RespuestaIncidencias.error(null, "m")));
    }
}

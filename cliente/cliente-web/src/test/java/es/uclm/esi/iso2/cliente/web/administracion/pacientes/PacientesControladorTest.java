package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.administracion.pacientes.RespuestaPacientes.TipoError;
import es.uclm.esi.iso2.servidor.administracion.pacientes.DatosPaciente;
import es.uclm.esi.iso2.servidor.administracion.pacientes.IGestionPacientesService;
import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoListadoPacientes;
import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoPaciente;
import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Tests del controlador del CU23 en el cliente web (sub-issue #121). Solo JUnit Jupiter: el servicio del
 * servidor se sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU23 cliente - Controlador de pacientes")
class PacientesControladorTest {

    private static final FichaPaciente FICHA = new FichaPaciente("PAC-1", new DocumentoIdentidad("12345678Z"), "Eva",
            "Ruiz", LocalDate.of(2000, 2, 29), "600000009", "eva@example.org");
    private static final ResultadoPaciente RESULTADO = new ResultadoPaciente(FICHA, "Guardado");
    private static final ResultadoListadoPacientes LISTADO = new ResultadoListadoPacientes(List.of(FICHA));

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IGestionPacientesService {
        String ultimaLlamada;
        DatosPaciente ultimosDatos;
        RuntimeException errorALanzar;

        private <T> T responder(String llamada, T resultado) {
            ultimaLlamada = llamada;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return resultado;
        }

        @Override
        public ResultadoListadoPacientes consultarPacientes(String idAdministrativo, String filtro) {
            return responder("listar " + idAdministrativo + " " + filtro, LISTADO);
        }

        @Override
        public ResultadoPaciente consultarPaciente(String idAdministrativo, String idPaciente) {
            return responder("consultar " + idAdministrativo + " " + idPaciente, RESULTADO);
        }

        @Override
        public ResultadoPaciente darDeAlta(String idAdministrativo, DatosPaciente datos) {
            ultimosDatos = datos;
            return responder("alta " + idAdministrativo, RESULTADO);
        }

        @Override
        public ResultadoPaciente modificar(String idAdministrativo, String idPaciente, DatosPaciente datos) {
            ultimosDatos = datos;
            return responder("modificar " + idAdministrativo + " " + idPaciente, RESULTADO);
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final PacientesControlador controlador = new PacientesControlador(servicio);

    private static FormularioPaciente nacidoEl(String fecha) {
        return new FormularioPaciente("12345678Z", "Eva", "Ruiz", fecha, "600000009", "eva@example.org");
    }

    @Nested
    @DisplayName("CA1 y CA2 - Pasa al servidor lo que escribe el administrativo")
    class Conversiones {

        @Test
        @DisplayName("CE: el alta y la modificación envían los datos con la fecha convertida")
        void altaYModificacion() {
            // Preparar
            DatosPaciente esperados = new DatosPaciente("12345678Z", "Eva", "Ruiz", LocalDate.of(2000, 2, 29),
                    "600000009", "eva@example.org");
            // Ejecutar y comprobar
            assertSame(RESULTADO, controlador.darDeAlta("ADMVO-1", nacidoEl(" 2000-02-29 ")).resultado());
            assertEquals("alta ADMVO-1", servicio.ultimaLlamada);
            assertEquals(esperados, servicio.ultimosDatos);
            servicio.ultimosDatos = null;
            assertSame(RESULTADO, controlador.modificar("ADMVO-1", "PAC-1", nacidoEl("2000-02-29")).resultado());
            assertEquals("modificar ADMVO-1 PAC-1", servicio.ultimaLlamada);
            assertEquals(esperados, servicio.ultimosDatos);
        }

        @Test
        @DisplayName("CE: el listado y la ficha envían el filtro y el paciente")
        void consultas() {
            // Ejecutar y comprobar
            assertSame(LISTADO, controlador.listar("ADMVO-1", "eva").resultado());
            assertEquals("listar ADMVO-1 eva", servicio.ultimaLlamada);
            assertSame(RESULTADO, controlador.consultar("ADMVO-1", "PAC-1").resultado());
            assertEquals("consultar ADMVO-1 PAC-1", servicio.ultimaLlamada);
        }

        @ParameterizedTest(name = "\"{0}\"")
        @NullSource
        @ValueSource(strings = {"", "  ", "29/02/2000", "2001-02-29", "ayer"})
        @DisplayName("ERR: una fecha vacía o no válida se envía como null para que la rechace el servidor")
        void fechaNoValida(String fecha) {
            // Ejecutar
            controlador.darDeAlta("ADMVO-1", nacidoEl(fecha));
            // Comprobar
            assertNull(servicio.ultimosDatos.fechaNacimiento());
        }
    }

    @Nested
    @DisplayName("CA3 - Traduce cada excepción del servidor a un error comprensible")
    class Errores {

        private void assertError(RuntimeException excepcion, TipoError esperado) {
            // Preparar
            servicio.errorALanzar = excepcion;
            // Ejecutar
            List<RespuestaPacientes<?>> respuestas = List.of(
                    controlador.listar("X", ""), controlador.consultar("X", "PAC-1"),
                    controlador.darDeAlta("X", nacidoEl("")), controlador.modificar("X", "PAC-1", nacidoEl("")));
            // Comprobar
            for (RespuestaPacientes<?> respuesta : respuestas) {
                assertAll(
                        () -> assertFalse(respuesta.esCorrecta()),
                        () -> assertEquals(esperado, respuesta.tipoError()),
                        () -> assertEquals("motivo", respuesta.mensaje()));
            }
        }

        @Test
        @DisplayName("SecurityException es un error de PERMISOS")
        void permisos() {
            assertError(new SecurityException("motivo"), TipoError.PERMISOS);
        }

        @Test
        @DisplayName("IllegalArgumentException es un error de VALIDACION")
        void validacion() {
            assertError(new IllegalArgumentException("motivo"), TipoError.VALIDACION);
        }

        @Test
        @DisplayName("IllegalStateException es un error de CONFLICTO")
        void conflicto() {
            assertError(new IllegalStateException("motivo"), TipoError.CONFLICTO);
        }
    }

    @Test
    @DisplayName("El formulario se rellena con los campos de una petición o con una ficha")
    void formularios() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(nacidoEl("2000-02-29"), FormularioPaciente.desdeFicha(FICHA)),
                () -> assertEquals(nacidoEl("x"), FormularioPaciente.desdeCampos(Map.of("documento", "12345678Z",
                        "nombre", "Eva", "apellidos", "Ruiz", "fechaNacimiento", "x", "telefono", "600000009",
                        "correo", "eva@example.org"))),
                () -> assertEquals(FormularioPaciente.vacio(), FormularioPaciente.desdeCampos(Map.of())));
    }

    @Test
    @DisplayName("ERR: hacen falta el servicio, un resultado en la respuesta correcta y un tipo en la de error")
    void dependenciasObligatorias() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new PacientesControlador(null)),
                () -> assertThrows(NullPointerException.class, () -> RespuestaPacientes.correcta(null)),
                () -> assertThrows(NullPointerException.class, () -> RespuestaPacientes.error(null, "motivo")),
                () -> assertTrue(RespuestaPacientes.correcta("x").esCorrecta()));
    }
}

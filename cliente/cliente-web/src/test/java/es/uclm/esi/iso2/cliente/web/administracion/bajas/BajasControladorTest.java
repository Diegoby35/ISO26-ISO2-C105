package es.uclm.esi.iso2.cliente.web.administracion.bajas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.bajas.RespuestaBajas.TipoError;
import es.uclm.esi.iso2.servidor.administracion.bajas.DatosBaja;
import es.uclm.esi.iso2.servidor.administracion.bajas.IBajaPacientesService;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoBajaPaciente;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoPacientesActivos;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResumenPaciente;

/**
 * Tests del controlador del CU24 en el cliente web (sub-issue #123). Solo JUnit Jupiter: el servicio del
 * servidor se sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU24 cliente - Controlador de bajas")
class BajasControladorTest {

    private static final ResumenPaciente PACIENTE = new ResumenPaciente("PAC-1", "12345678Z", "Eva", "Ruiz");
    private static final ResultadoBajaPaciente BAJA =
            new ResultadoBajaPaciente(PACIENTE, LocalDate.of(2026, 12, 7), "Traslado", "Dado de baja");
    private static final ResultadoPacientesActivos LISTADO = new ResultadoPacientesActivos(List.of(PACIENTE));

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IBajaPacientesService {
        String ultimaLlamada;
        DatosBaja ultimosDatos;
        RuntimeException errorALanzar;

        private <T> T responder(String llamada, T resultado) {
            ultimaLlamada = llamada;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return resultado;
        }

        @Override
        public ResultadoPacientesActivos consultarPacientesActivos(String idAdministrativo, String filtro) {
            return responder("listar " + idAdministrativo + " " + filtro, LISTADO);
        }

        @Override
        public ResultadoBajaPaciente consultarPaciente(String idAdministrativo, String idPaciente) {
            return responder("consultar " + idAdministrativo + " " + idPaciente, BAJA);
        }

        @Override
        public ResultadoBajaPaciente darDeBaja(String idAdministrativo, DatosBaja datos) {
            ultimosDatos = datos;
            return responder("baja " + idAdministrativo, BAJA);
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final BajasControlador controlador = new BajasControlador(servicio);

    @Nested
    @DisplayName("Llamadas correctas")
    class Correctas {

        @Test
        @DisplayName("CE: el listado pasa el administrativo y el filtro y devuelve el resultado")
        void listar() {
            // Ejecutar
            RespuestaBajas<ResultadoPacientesActivos> respuesta = controlador.listar("ADMVO-1", "eva");
            // Comprobar
            assertAll(
                    () -> assertEquals("listar ADMVO-1 eva", servicio.ultimaLlamada),
                    () -> assertSame(LISTADO, respuesta.resultado()),
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertNull(respuesta.tipoError()));
        }

        @Test
        @DisplayName("CE: la consulta pide el paciente indicado")
        void consultar() {
            // Ejecutar
            RespuestaBajas<ResultadoBajaPaciente> respuesta = controlador.consultar("ADMVO-1", "PAC-1");
            // Comprobar
            assertAll(
                    () -> assertEquals("consultar ADMVO-1 PAC-1", servicio.ultimaLlamada),
                    () -> assertSame(BAJA, respuesta.resultado()));
        }

        @Test
        @DisplayName("CE: la baja envía el paciente y el motivo tal como se escribieron, sin validarlos")
        void darDeBaja() {
            // Ejecutar
            RespuestaBajas<ResultadoBajaPaciente> respuesta = controlador.darDeBaja("ADMVO-1", " PAC-1 ", "  ");
            // Comprobar
            assertAll(
                    () -> assertEquals("baja ADMVO-1", servicio.ultimaLlamada),
                    () -> assertEquals(new DatosBaja(" PAC-1 ", "  "), servicio.ultimosDatos),
                    () -> assertSame(BAJA, respuesta.resultado()));
        }
    }

    @Nested
    @DisplayName("Errores del servidor")
    class Errores {

        @Test
        @DisplayName("ERR: los permisos, los datos y el estado se traducen a su tipo de error con su mensaje")
        void traduceLasTresExcepciones() {
            // Ejecutar y comprobar
            servicio.errorALanzar = new SecurityException("Sin permiso");
            RespuestaBajas<ResultadoPacientesActivos> permisos = controlador.listar("MED-1", null);
            servicio.errorALanzar = new IllegalArgumentException("Falta el motivo");
            RespuestaBajas<ResultadoBajaPaciente> datos = controlador.darDeBaja("ADMVO-1", "PAC-1", null);
            servicio.errorALanzar = new IllegalStateException("Ya está de baja");
            RespuestaBajas<ResultadoBajaPaciente> estado = controlador.consultar("ADMVO-1", "PAC-1");
            assertAll(
                    () -> assertEquals(TipoError.PERMISOS, permisos.tipoError()),
                    () -> assertEquals("Sin permiso", permisos.mensaje()),
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.VALIDACION, datos.tipoError()),
                    () -> assertEquals("Falta el motivo", datos.mensaje()),
                    () -> assertEquals(TipoError.CONFLICTO, estado.tipoError()),
                    () -> assertNull(estado.resultado()));
        }

        @Test
        @DisplayName("ERR: otra excepción no se oculta")
        void otraExcepcion() {
            // Preparar
            servicio.errorALanzar = new UnsupportedOperationException();
            // Ejecutar y comprobar
            assertThrows(UnsupportedOperationException.class, () -> controlador.listar("ADMVO-1", null));
        }

        @Test
        @DisplayName("ERR: el controlador necesita su servicio y una respuesta necesita su resultado o su tipo")
        void nulos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new BajasControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaBajas.correcta(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaBajas.error(null, "x")));
        }
    }
}

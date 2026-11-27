package es.uclm.esi.iso2.cliente.web.medico.informes;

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

import es.uclm.esi.iso2.cliente.web.medico.informes.RespuestaInforme.TipoError;
import es.uclm.esi.iso2.servidor.medico.informes.DatosInforme;
import es.uclm.esi.iso2.servidor.medico.informes.ICreacionInformesService;
import es.uclm.esi.iso2.servidor.medico.informes.ResultadoInforme;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;

/**
 * Tests del controlador del CU18 en el cliente web (sub-issue #111). Solo JUnit Jupiter: el servicio del
 * servidor se sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU18 cliente - Controlador de creación de informes")
class InformesControladorTest {

    private static final LocalDateTime CITADA = LocalDateTime.of(2026, 11, 19, 10, 0);
    private static final ResultadoInforme RESULTADO = new ResultadoInforme("CITA-1", "PAC-1", CITADA, "RX",
            "Radiografía", new RegistroRealizacion("CITA-1", "SOL-1", "MED-1", CITADA, null, false, false),
            EstadoSolicitud.REALIZADA, List.of());

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements ICreacionInformesService {
        String ultimaOperacion;
        String ultimoMedico;
        String ultimaCita;
        DatosInforme ultimosDatos;
        RuntimeException errorALanzar;

        private ResultadoInforme responder(String operacion, String idMedico, String idCita) {
            ultimaOperacion = operacion;
            ultimoMedico = idMedico;
            ultimaCita = idCita;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return RESULTADO;
        }

        @Override
        public ResultadoInforme consultarPrueba(String idMedico, String idCita) {
            return responder("consultar", idMedico, idCita);
        }

        @Override
        public ResultadoInforme guardarBorrador(String idMedico, DatosInforme datos) {
            ultimosDatos = datos;
            return responder("borrador", idMedico, datos.idCita());
        }

        @Override
        public ResultadoInforme firmarInforme(String idMedico, String idCita) {
            return responder("firmar", idMedico, idCita);
        }

        @Override
        public ResultadoInforme crearNuevaVersion(String idMedico, String idCita) {
            return responder("nueva versión", idMedico, idCita);
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final InformesControlador controlador = new InformesControlador(servicio);

    @Nested
    @DisplayName("Llamadas correctas al servidor")
    class LlamadasCorrectas {

        @Test
        @DisplayName("Ver una prueba pasa el médico y la cita al servidor y devuelve su resultado")
        void verPrueba() {
            // Ejecutar
            RespuestaInforme respuesta = controlador.verPrueba("MED-1", "CITA-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(RESULTADO, respuesta.resultado()),
                    () -> assertEquals("consultar", servicio.ultimaOperacion),
                    () -> assertEquals("MED-1", servicio.ultimoMedico),
                    () -> assertEquals("CITA-1", servicio.ultimaCita));
        }

        @Test
        @DisplayName("Guardar el borrador envía los tres apartados tal cual, sin validarlos")
        void guardarBorrador() {
            // Ejecutar
            controlador.guardarBorrador(FormularioInforme.desdeCampos(Map.of("idMedico", "MED-1", "idCita", "CITA-1",
                    "hallazgos", "Sin alteraciones", "conclusion", " ")));
            // Comprobar
            assertAll(
                    () -> assertEquals(new DatosInforme("CITA-1", "Sin alteraciones", " ", null), servicio.ultimosDatos),
                    () -> assertEquals("MED-1", servicio.ultimoMedico));
        }

        @Test
        @DisplayName("Firmar y crear una nueva versión llaman a su operación con el médico y la cita")
        void firmarYNuevaVersion() {
            // Ejecutar y comprobar
            controlador.firmar("MED-1", "CITA-1");
            assertEquals("firmar", servicio.ultimaOperacion);
            controlador.nuevaVersion("MED-2", "CITA-2");
            assertAll(
                    () -> assertEquals("nueva versión", servicio.ultimaOperacion),
                    () -> assertEquals("MED-2", servicio.ultimoMedico),
                    () -> assertEquals("CITA-2", servicio.ultimaCita));
        }
    }

    @Nested
    @DisplayName("Traducción de errores del servidor")
    class Errores {

        @Test
        @DisplayName("Cada excepción se traduce a su tipo de error con el mismo mensaje")
        void traduceErrores() {
            // Preparar y ejecutar
            servicio.errorALanzar = new SecurityException("No es de un paciente a su cargo");
            RespuestaInforme permisos = controlador.verPrueba("MED-2", "CITA-1");
            servicio.errorALanzar = new IllegalArgumentException("Faltan las recomendaciones");
            RespuestaInforme validacion = controlador.firmar("MED-1", "CITA-1");
            servicio.errorALanzar = new IllegalStateException("Ya firmado");
            RespuestaInforme conflicto = controlador.nuevaVersion("MED-1", "CITA-1");
            // Comprobar
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.tipoError()),
                    () -> assertEquals("No es de un paciente a su cargo", permisos.mensaje()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.tipoError()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.tipoError()),
                    () -> assertNull(conflicto.resultado()));
        }

        @Test
        @DisplayName("ERR: el controlador exige un servicio y la respuesta, un resultado o un tipo de error")
        void argumentosObligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new InformesControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaInforme.error(null, "x")),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaInforme.correcta(null)));
        }
    }
}

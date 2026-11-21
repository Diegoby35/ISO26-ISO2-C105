package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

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

import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaGestionSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.DatosModificacionSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IGestionSolicitudesService;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoGestionSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Tests del controlador del CU14 en el cliente web (sub-issue #103). Solo JUnit Jupiter: el servicio del
 * servidor se sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU14 cliente - Controlador de gestión de solicitudes")
class GestionSolicitudesControladorTest {

    private static final ResultadoGestionSolicitud SOLICITUD = new ResultadoGestionSolicitud("SOL-1", "PAC-1",
            "RX-TORAX", "Radiografía de tórax", "Tos", "Descartar neumonía", Prioridad.PREFERENTE,
            LocalDateTime.of(2026, 11, 21, 9, 0), EstadoSolicitud.PENDIENTE, true);
    private static final TipoPrueba RX = new TipoPrueba("RX-TORAX", "Radiografía de tórax", Modalidad.RADIOGRAFIA,
            RequisitosPrueba.ninguno());

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IGestionSolicitudesService {
        String ultimaOperacion;
        String ultimoMedico;
        String ultimaSolicitud;
        DatosModificacionSolicitud ultimosDatos;
        RuntimeException errorALanzar;

        private ResultadoGestionSolicitud responder(String operacion, String idMedico, String idSolicitud) {
            ultimaOperacion = operacion;
            ultimoMedico = idMedico;
            ultimaSolicitud = idSolicitud;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return SOLICITUD;
        }

        @Override
        public List<ResultadoGestionSolicitud> consultarSolicitudes(String idMedico) {
            return List.of(responder("listar", idMedico, null));
        }

        @Override
        public ResultadoGestionSolicitud consultarSolicitud(String idMedico, String idSolicitud) {
            return responder("ver", idMedico, idSolicitud);
        }

        @Override
        public ResultadoGestionSolicitud modificarSolicitud(String idMedico, DatosModificacionSolicitud datos) {
            ultimosDatos = datos;
            return responder("modificar", idMedico, datos.idSolicitud());
        }

        @Override
        public ResultadoGestionSolicitud eliminarSolicitud(String idMedico, String idSolicitud) {
            return responder("eliminar", idMedico, idSolicitud);
        }

        @Override
        public List<TipoPrueba> consultarCatalogo() {
            return List.of(RX);
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final GestionSolicitudesControlador controlador = new GestionSolicitudesControlador(servicio);

    private static FormularioModificacion formulario(String prioridad) {
        return new FormularioModificacion("SOL-1", "TAC-ABD", "Dolor", "Valorar", prioridad);
    }

    @Nested
    @DisplayName("Llamadas correctas al servidor")
    class LlamadasCorrectas {

        @Test
        @DisplayName("Mis solicitudes pasa el médico al servidor y devuelve su lista")
        void misSolicitudes() {
            // Ejecutar
            RespuestaGestionSolicitudes r = controlador.misSolicitudes("MED-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(r.esCorrecta()),
                    () -> assertEquals(List.of(SOLICITUD), r.solicitudes()),
                    () -> assertEquals("listar", servicio.ultimaOperacion),
                    () -> assertEquals("MED-1", servicio.ultimoMedico));
        }

        @Test
        @DisplayName("Ver una solicitud pasa el médico y la solicitud al servidor")
        void verSolicitud() {
            // Ejecutar
            RespuestaGestionSolicitudes r = controlador.verSolicitud("MED-1", "SOL-1");
            // Comprobar
            assertAll(
                    () -> assertSame(SOLICITUD, r.solicitud()),
                    () -> assertEquals("ver", servicio.ultimaOperacion),
                    () -> assertEquals("SOL-1", servicio.ultimaSolicitud));
        }

        @Test
        @DisplayName("Modificar convierte el formulario en los datos del contrato")
        void modificar() {
            // Ejecutar
            RespuestaGestionSolicitudes r = controlador.modificar("MED-1", formulario("urgente"));
            // Comprobar
            assertAll(
                    () -> assertSame(SOLICITUD, r.solicitud()),
                    () -> assertEquals("MED-1", servicio.ultimoMedico),
                    () -> assertEquals(new DatosModificacionSolicitud("SOL-1", "TAC-ABD", "Dolor", "Valorar",
                            Prioridad.URGENTE), servicio.ultimosDatos));
        }

        @Test
        @DisplayName("Eliminar pasa el médico y la solicitud al servidor")
        void eliminar() {
            // Ejecutar
            RespuestaGestionSolicitudes r = controlador.eliminar("MED-1", "SOL-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(r.esCorrecta()),
                    () -> assertEquals("eliminar", servicio.ultimaOperacion),
                    () -> assertEquals("SOL-1", servicio.ultimaSolicitud));
        }

        @Test
        @DisplayName("Los tipos disponibles son los del catálogo del servidor")
        void tipos() {
            assertEquals(List.of(RX), controlador.tiposDisponibles());
        }
    }

    @Nested
    @DisplayName("Conversión de la prioridad (CE, VL, ERR)")
    class ConversionPrioridad {

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"ORDINARIA", "ordinaria", "  Ordinaria  "})
        @DisplayName("CE válida: se reconoce sin importar mayúsculas ni espacios")
        void valida(String texto) {
            controlador.modificar("MED-1", formulario(texto));
            assertEquals(Prioridad.ORDINARIA, servicio.ultimosDatos.prioridad());
        }

        @ParameterizedTest(name = "\"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "MUY-URGENTE"})
        @DisplayName("CE no válida: se envía null y es el servidor quien la rechaza")
        void noValida(String texto) {
            controlador.modificar("MED-1", formulario(texto));
            assertNull(servicio.ultimosDatos.prioridad());
        }
    }

    @Nested
    @DisplayName("Traducción de los errores del servidor")
    class Errores {

        @Test
        @DisplayName("SecurityException se traduce a PERMISOS")
        void permisos() {
            servicio.errorALanzar = new SecurityException("No es suya");
            RespuestaGestionSolicitudes r = controlador.eliminar("MED-1", "SOL-2");
            assertAll(
                    () -> assertFalse(r.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, r.tipoError()),
                    () -> assertEquals("No es suya", r.mensaje()));
        }

        @Test
        @DisplayName("IllegalArgumentException se traduce a VALIDACION")
        void validacion() {
            servicio.errorALanzar = new IllegalArgumentException("Falta la justificación");
            assertEquals(TipoError.VALIDACION, controlador.modificar("MED-1", formulario("URGENTE")).tipoError());
        }

        @Test
        @DisplayName("IllegalStateException se traduce a CONFLICTO")
        void conflicto() {
            servicio.errorALanzar = new IllegalStateException("Ya está citada");
            assertEquals(TipoError.CONFLICTO, controlador.verSolicitud("MED-1", "SOL-1").tipoError());
        }

        @Test
        @DisplayName("Un error al listar no rompe la página")
        void errorAlListar() {
            servicio.errorALanzar = new SecurityException("No es médico");
            assertEquals(TipoError.PERMISOS, controlador.misSolicitudes("ADM-1").tipoError());
        }

        @Test
        @DisplayName("ERR: sin formulario no se llama al servidor")
        void sinFormulario() {
            RespuestaGestionSolicitudes r = controlador.modificar("MED-1", null);
            assertAll(
                    () -> assertEquals(TipoError.VALIDACION, r.tipoError()),
                    () -> assertNull(servicio.ultimaOperacion));
        }
    }

    @Test
    @DisplayName("El controlador exige un servicio y la respuesta de error exige su tipo")
    void rechazaNulos() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new GestionSolicitudesControlador(null)),
                () -> assertThrows(NullPointerException.class, () -> RespuestaGestionSolicitudes.error(null, "x")));
    }
}

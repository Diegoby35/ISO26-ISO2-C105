package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaSolicitud.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.DatosSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaSolicitudPruebas;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ISolicitudPruebasService;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Tests del controlador del CU11 en el cliente web (sub-issue #97). Solo JUnit 5: el servicio del
 * servidor se sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU11 cliente - Controlador de solicitud de pruebas")
class SolicitudPruebaControladorTest {

    private static final TipoPrueba RX = new TipoPrueba("RX-TORAX", "Radiografía de tórax",
            Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno());
    private static final ResultadoSolicitud OK =
            new ResultadoSolicitud("SOL-1", EstadoSolicitud.PENDIENTE, RequisitosPrueba.ninguno());

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements ISolicitudPruebasService {
        String ultimoMedico;
        DatosSolicitud ultimosDatos;
        RuntimeException errorALanzar;

        @Override
        public ResultadoSolicitud solicitarPrueba(String idMedico, DatosSolicitud datos) {
            ultimoMedico = idMedico;
            ultimosDatos = datos;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return OK;
        }

        @Override
        public List<TipoPrueba> consultarCatalogo() {
            return List.of(RX);
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final SolicitudPruebaControlador controlador = new SolicitudPruebaControlador(servicio);

    private static FormularioSolicitud formulario(String prioridad) {
        return new FormularioSolicitud("PAC-1", "RX-TORAX", "Tos persistente", "Descartar neumonía", prioridad);
    }

    @Nested
    @DisplayName("Envío correcto")
    class EnvioCorrecto {

        @Test
        @DisplayName("pasa al servidor el médico y los datos del formulario y devuelve su confirmación")
        void pasaDatosAlServidor() {
            RespuestaSolicitud respuesta = controlador.enviar("MED-1", formulario("URGENTE"));

            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(OK, respuesta.resultado()),
                    () -> assertEquals("MED-1", servicio.ultimoMedico),
                    () -> assertEquals(new DatosSolicitud("PAC-1", "RX-TORAX", "Tos persistente",
                            "Descartar neumonía", Prioridad.URGENTE), servicio.ultimosDatos));
        }

        @ParameterizedTest(name = "prioridad \"{0}\"")
        @ValueSource(strings = {"preferente", " Preferente ", "PREFERENTE"})
        @DisplayName("acepta la prioridad sin distinguir mayúsculas ni espacios")
        void prioridadFlexible(String texto) {
            controlador.enviar("MED-1", formulario(texto));

            assertEquals(Prioridad.PREFERENTE, servicio.ultimosDatos.prioridad());
        }

        @Test
        @DisplayName("ofrece los tipos de prueba del catálogo del servidor")
        void tiposDelCatalogo() {
            assertEquals(List.of(RX), controlador.tiposDisponibles());
        }
    }

    @Nested
    @DisplayName("Errores del servidor presentados de forma comprensible")
    class Errores {

        @Test
        @DisplayName("un error de permisos se presenta como PERMISOS con el mensaje del servidor")
        void errorPermisos() {
            servicio.errorALanzar = new SecurityException("Solo un médico autorizado...");

            RespuestaSolicitud respuesta = controlador.enviar("ADM-1", formulario("URGENTE"));

            assertFalse(respuesta.esCorrecta());
            assertEquals(TipoError.PERMISOS, respuesta.tipoError());
            assertEquals("Solo un médico autorizado...", respuesta.mensaje());
        }

        @Test
        @DisplayName("un error de datos se presenta como VALIDACION con el mensaje del servidor")
        void errorValidacion() {
            servicio.errorALanzar = new IllegalArgumentException("El campo 'justificación' es obligatorio.");

            RespuestaSolicitud respuesta = controlador.enviar("MED-1", formulario("URGENTE"));

            assertEquals(TipoError.VALIDACION, respuesta.tipoError());
            assertEquals("El campo 'justificación' es obligatorio.", respuesta.mensaje());
        }

        @ParameterizedTest(name = "prioridad = [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" ", "MUY_URGENTE"})
        @DisplayName("una prioridad no reconocida se envía vacía y es el servidor quien la rechaza")
        void prioridadNoReconocida(String texto) {
            controlador.enviar("MED-1", formulario(texto));

            assertNull(servicio.ultimosDatos.prioridad());
        }

        @Test
        @DisplayName("sin formulario no llama al servidor")
        void sinFormulario() {
            RespuestaSolicitud respuesta = controlador.enviar("MED-1", null);

            assertEquals(TipoError.VALIDACION, respuesta.tipoError());
            assertNull(servicio.ultimosDatos);
        }

        @Test
        @DisplayName("rechaza construirse sin servicio")
        void sinServicio() {
            assertThrows(NullPointerException.class, () -> new SolicitudPruebaControlador(null));
        }
    }

    @Nested
    @DisplayName("Integración con el servidor real en memoria (D-13)")
    class ConServidorReal {

        private final SolicitudPruebaControlador real =
                new SolicitudPruebaControlador(FabricaSolicitudPruebas.crearConDatosDeEjemplo());

        @Test
        @DisplayName("un médico registra una solicitud para su paciente (CA1)")
        void medicoRegistra() {
            RespuestaSolicitud respuesta = real.enviar("MED-1", formulario("ordinaria"));

            assertTrue(respuesta.esCorrecta());
            assertEquals(EstadoSolicitud.PENDIENTE, respuesta.resultado().estado());
        }

        @Test
        @DisplayName("un usuario que no es médico recibe un error de permisos (CA4)")
        void noMedico() {
            assertEquals(TipoError.PERMISOS, real.enviar("ADM-1", formulario("ordinaria")).tipoError());
        }

        @Test
        @DisplayName("sin prioridad recibe un error de validación del servidor (CA2)")
        void sinPrioridad() {
            assertEquals(TipoError.VALIDACION, real.enviar("MED-1", formulario("")).tipoError());
        }
    }
}

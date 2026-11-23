package es.uclm.esi.iso2.cliente.web.medico.realizacion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.realizacion.RespuestaRealizacion.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.medico.realizacion.DatosRealizacion;
import es.uclm.esi.iso2.servidor.medico.realizacion.IRegistroRealizacionService;
import es.uclm.esi.iso2.servidor.medico.realizacion.ResultadoRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;

/**
 * Tests del controlador del CU20 en el cliente web (sub-issue #115). Solo JUnit Jupiter: el servicio del
 * servidor se sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU20 cliente - Controlador del registro de realización")
class RealizacionControladorTest {

    private static final ResultadoRealizacion RESULTADO = new ResultadoRealizacion("CITA-1",
            LocalDateTime.of(2026, 11, 19, 10, 0), "SALA-1", "RX", "Radiografía", "", false,
            EstadoCita.PROGRAMADA, EstadoSolicitud.CITADA, null);

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IRegistroRealizacionService {
        String ultimoMedico;
        String ultimaCita;
        DatosRealizacion ultimosDatos;
        RuntimeException errorALanzar;

        private ResultadoRealizacion responder(String idMedico, String idCita) {
            ultimoMedico = idMedico;
            ultimaCita = idCita;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return RESULTADO;
        }

        @Override
        public ResultadoRealizacion consultarCita(String idMedico, String idCita) {
            return responder(idMedico, idCita);
        }

        @Override
        public ResultadoRealizacion registrarRealizacion(String idMedico, DatosRealizacion datos) {
            ultimosDatos = datos;
            return responder(idMedico, datos.idCita());
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final RealizacionControlador controlador = new RealizacionControlador(servicio);

    @Nested
    @DisplayName("Llamadas correctas al servidor")
    class LlamadasCorrectas {

        @Test
        @DisplayName("Ver una cita pasa el médico y la cita al servidor y devuelve su resultado")
        void verCita() {
            // Ejecutar
            RespuestaRealizacion respuesta = controlador.verCita("MED-1", "CITA-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(RESULTADO, respuesta.resultado()),
                    () -> assertEquals("MED-1", servicio.ultimoMedico),
                    () -> assertEquals("CITA-1", servicio.ultimaCita));
        }

        @Test
        @DisplayName("Registrar convierte la fecha y hora (sin espacios) y las casillas marcadas a true")
        void registrar() {
            // Ejecutar
            controlador.registrar(new FormularioRealizacion("MED-1", "CITA-1", " 2026-11-19T10:25 ",
                    "Sin incidencias", "si", "si"));
            // Comprobar
            assertEquals(new DatosRealizacion("CITA-1", LocalDateTime.of(2026, 11, 19, 10, 25), "Sin incidencias",
                    true, true), servicio.ultimosDatos);
        }

        @Test
        @DisplayName("Las casillas sin marcar (campo ausente o vacío) se envían como false")
        void casillasSinMarcar() {
            // Ejecutar
            controlador.registrar(FormularioRealizacion.desdeCampos(
                    Map.of("idMedico", "MED-1", "idCita", "CITA-1", "consentimiento", "")));
            // Comprobar
            assertAll(
                    () -> assertFalse(servicio.ultimosDatos.preparacionConfirmada()),
                    () -> assertFalse(servicio.ultimosDatos.consentimientoConfirmado()),
                    () -> assertNull(servicio.ultimosDatos.observaciones()));
        }

        @Test
        @DisplayName("ERR: una fecha vacía, nula o mal escrita se envía como null y la rechaza el servidor")
        void fechaNoReconocida() {
            // Ejecutar y comprobar
            controlador.registrar(new FormularioRealizacion("MED-1", "CITA-1", "19/11/2026 10:25", null, null, null));
            assertNull(servicio.ultimosDatos.fechaHora());
            controlador.registrar(new FormularioRealizacion("MED-1", "CITA-1", " ", null, null, null));
            assertNull(servicio.ultimosDatos.fechaHora());
            controlador.registrar(FormularioRealizacion.soloCita("MED-1", "CITA-1"));
            assertNull(servicio.ultimosDatos.fechaHora());
        }
    }

    @Nested
    @DisplayName("Traducción de errores del servidor")
    class Errores {

        @Test
        @DisplayName("Cada excepción se traduce a su tipo de error con el mismo mensaje")
        void traduceErrores() {
            // Preparar y ejecutar
            servicio.errorALanzar = new SecurityException("Sin permiso");
            RespuestaRealizacion permisos = controlador.verCita("ADMVO-1", "CITA-1");
            servicio.errorALanzar = new IllegalArgumentException("Confirme el consentimiento");
            RespuestaRealizacion validacion = controlador.registrar(FormularioRealizacion.soloCita("MED-1", "CITA-1"));
            servicio.errorALanzar = new IllegalStateException("Ya registrada");
            RespuestaRealizacion conflicto = controlador.registrar(FormularioRealizacion.soloCita("MED-1", "CITA-1"));
            // Comprobar
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.tipoError()),
                    () -> assertEquals("Sin permiso", permisos.mensaje()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.tipoError()),
                    () -> assertEquals("Confirme el consentimiento", validacion.mensaje()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.tipoError()),
                    () -> assertNull(conflicto.resultado()));
        }

        @Test
        @DisplayName("ERR: el controlador exige un servicio y la respuesta, un resultado o un tipo de error")
        void argumentosObligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new RealizacionControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaRealizacion.error(null, "x")),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaRealizacion.correcta(null)));
        }
    }
}

package es.uclm.esi.iso2.cliente.web.paciente.cancelaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.paciente.cancelaciones.RespuestaCancelacionesPaciente.TipoError;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.DatosSolicitudCancelacion;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ICancelacionCitasPacienteService;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoAgendaPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoSolicitudCancelacion;

@DisplayName("CU04 cliente - Controlador de la cancelación de citas por el paciente")
class CancelacionesPacienteControladorTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 10, 12, 0);

    /** Doble del servicio escrito a mano: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements ICancelacionCitasPacienteService {
        String ultimoPaciente;
        DatosSolicitudCancelacion ultimosDatos;
        RuntimeException error;
        final ResultadoAgendaPaciente agenda = new ResultadoAgendaPaciente("PAC-3", List.of(), List.of());
        final ResultadoSolicitudCancelacion solicitud = new ResultadoSolicitudCancelacion("CAN-1", "CITA-1", FECHA,
                FECHA.minusDays(3), OrigenCancelacion.PACIENTE, "Motivo", "Cancelada");

        @Override
        public ResultadoAgendaPaciente consultarAgenda(String idPaciente) {
            ultimoPaciente = idPaciente;
            if (error != null) {
                throw error;
            }
            return agenda;
        }

        @Override
        public ResultadoSolicitudCancelacion solicitarCancelacion(String idPaciente, DatosSolicitudCancelacion datos) {
            ultimoPaciente = idPaciente;
            ultimosDatos = datos;
            if (error != null) {
                throw error;
            }
            return solicitud;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final CancelacionesPacienteControlador controlador = new CancelacionesPacienteControlador(servicio);

    @Test
    @DisplayName("CE: consultar pasa el paciente sin espacios y devuelve la agenda del servidor")
    void consultar() {
        // Ejecutar
        RespuestaCancelacionesPaciente respuesta = controlador.consultarAgenda(" PAC-3 ");
        // Comprobar
        assertAll(
                () -> assertSame(servicio.agenda, respuesta.agenda()),
                () -> assertNull(respuesta.solicitud()),
                () -> assertEquals("PAC-3", servicio.ultimoPaciente));
    }

    @Test
    @DisplayName("CE: solicitar pasa paciente, cita y motivo y devuelve la solicitud finalizada")
    void solicitar() {
        // Ejecutar
        RespuestaCancelacionesPaciente respuesta = controlador.solicitarCancelacion("PAC-3", " CITA-1", " Viaje ");
        // Comprobar
        assertAll(
                () -> assertTrue(respuesta.esCorrecta()),
                () -> assertSame(servicio.solicitud, respuesta.solicitud()),
                () -> assertEquals(new DatosSolicitudCancelacion("CITA-1", "Viaje"), servicio.ultimosDatos));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("VL: los textos vacíos llegan al servidor como null, sin validarlos en el cliente")
    void vaciosANull(String texto) {
        // Ejecutar
        controlador.solicitarCancelacion(texto, texto, texto);
        // Comprobar
        assertAll(
                () -> assertNull(servicio.ultimoPaciente),
                () -> assertEquals(new DatosSolicitudCancelacion(null, null), servicio.ultimosDatos));
    }

    @Test
    @DisplayName("ERR: traduce SecurityException, IllegalArgumentException e IllegalStateException")
    void traduccion() {
        // Ejecutar
        servicio.error = new SecurityException("Sin permiso");
        RespuestaCancelacionesPaciente permisos = controlador.consultarAgenda("ADMVO-1");
        servicio.error = new IllegalArgumentException("Falta el motivo");
        RespuestaCancelacionesPaciente validacion = controlador.solicitarCancelacion("PAC-3", "CITA-1", null);
        servicio.error = new IllegalStateException("Ya cancelada");
        RespuestaCancelacionesPaciente conflicto = controlador.solicitarCancelacion("PAC-3", "CITA-1", "M");
        servicio.error = new SecurityException();
        RespuestaCancelacionesPaciente sinMensaje = controlador.consultarAgenda("X");
        // Comprobar
        assertAll(
                () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                () -> assertEquals("Sin permiso", permisos.mensajeError()),
                () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                () -> assertEquals(TipoError.CONFLICTO, conflicto.error()),
                () -> assertEquals("", sinMensaje.mensajeError()),
                () -> assertThrows(NullPointerException.class, () -> new CancelacionesPacienteControlador(null)));
    }
}

package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import static es.uclm.esi.iso2.cliente.web.paciente.notificaciones.DatosNotificaciones.CITA;
import static es.uclm.esi.iso2.cliente.web.paciente.notificaciones.DatosNotificaciones.NOTIFICACION;
import static es.uclm.esi.iso2.cliente.web.paciente.notificaciones.DatosNotificaciones.NOTIFICACION_AJENA;
import static es.uclm.esi.iso2.cliente.web.paciente.notificaciones.DatosNotificaciones.PACIENTE;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.NotificacionRecordatoriosServiceImpl;

@DisplayName("CU05 cliente - Controlador de recordatorios de citas")
class NotificacionesControladorTest {

    private final NotificacionesControlador controlador =
            new NotificacionesControlador(DatosNotificaciones.servicioConRecordatoriosEnviados());

    @Test
    @DisplayName("el buzón muestra el recordatorio enviado y consultarlo no lo marca como leído")
    void buzonSoloLee() {
        // Ejecutar
        controlador.consultarBuzonPaciente(PACIENTE, null);
        RespuestaNotificaciones buzon = controlador.consultarBuzonPaciente(" " + PACIENTE + " ", null);
        // Comprobar
        assertAll(
                () -> assertEquals(PACIENTE, buzon.idPaciente()),
                () -> assertEquals(1, buzon.recordatorios().size()),
                () -> assertEquals(EstadoNotificacion.ENVIADA, buzon.recordatorios().get(0).estado()),
                () -> assertNull(buzon.mensajeError()),
                () -> assertNull(buzon.instrucciones()));
    }

    @Test
    @DisplayName("con una cita propia muestra sus instrucciones de preparación")
    void instruccionesPropias() {
        RespuestaNotificaciones respuesta = controlador.consultarBuzonPaciente(PACIENTE, CITA);
        assertAll(
                () -> assertNotNull(respuesta.instrucciones()),
                () -> assertEquals(CITA, respuesta.instrucciones().idCita()),
                () -> assertEquals(1, respuesta.recordatorios().size()));
    }

    @ParameterizedTest(name = "cita {0}")
    @ValueSource(strings = {DatosNotificaciones.CITA_AJENA, "NO-EXISTE"})
    @DisplayName("ERR: una cita ajena y una inexistente dan el mismo error y el buzón se sigue viendo")
    void citaAjenaOInexistente(String cita) {
        RespuestaNotificaciones respuesta = controlador.consultarBuzonPaciente(PACIENTE, cita);
        assertAll(
                () -> assertEquals(NotificacionRecordatoriosServiceImpl.CITA_NO_ENCONTRADA, respuesta.mensajeError()),
                () -> assertNull(respuesta.instrucciones()),
                () -> assertEquals(1, respuesta.recordatorios().size()));
    }

    @Test
    @DisplayName("marcar como leído cambia el estado y avisa")
    void marcaComoLeida() {
        RespuestaNotificaciones respuesta = controlador.marcarComoLeida(PACIENTE, NOTIFICACION);
        assertAll(
                () -> assertEquals(NotificacionesControlador.MARCADA_COMO_LEIDA, respuesta.mensajeExito()),
                () -> assertEquals(EstadoNotificacion.LEIDA, respuesta.recordatorios().get(0).estado()),
                () -> assertNull(respuesta.mensajeError()));
    }

    @Test
    @DisplayName("ERR: no se puede marcar el recordatorio de otro paciente")
    void marcarAjena() {
        RespuestaNotificaciones respuesta = controlador.marcarComoLeida(PACIENTE, NOTIFICACION_AJENA);
        assertAll(
                () -> assertEquals(NotificacionRecordatoriosServiceImpl.NOTIFICACION_NO_ENCONTRADA, respuesta.mensajeError()),
                () -> assertNull(respuesta.mensajeExito()),
                () -> assertEquals(EstadoNotificacion.ENVIADA, respuesta.recordatorios().get(0).estado()));
    }

    @ParameterizedTest(name = "paciente \"{0}\"")
    @ValueSource(strings = {"", "PAC-NO-EXISTE"})
    @DisplayName("ERR: un paciente vacío o que no existe muestra el error sin recordatorios")
    void pacienteNoValido(String paciente) {
        RespuestaNotificaciones respuesta = controlador.consultarBuzonPaciente(paciente, null);
        assertAll(
                () -> assertNotNull(respuesta.mensajeError()),
                () -> assertTrue(respuesta.recordatorios().isEmpty()));
    }

    @Test
    @DisplayName("ERR: el controlador necesita el servicio")
    void sinServicio() {
        assertThrows(NullPointerException.class, () -> new NotificacionesControlador(null));
    }
}

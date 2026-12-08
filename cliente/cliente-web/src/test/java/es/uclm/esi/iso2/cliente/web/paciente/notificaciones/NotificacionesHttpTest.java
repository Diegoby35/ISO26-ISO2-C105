package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import static es.uclm.esi.iso2.cliente.web.paciente.notificaciones.DatosNotificaciones.CITA;
import static es.uclm.esi.iso2.cliente.web.paciente.notificaciones.DatosNotificaciones.NOTIFICACION;
import static es.uclm.esi.iso2.cliente.web.paciente.notificaciones.DatosNotificaciones.PACIENTE;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.NotificacionRecordatoriosServiceImpl;

@DisplayName("CU05 cliente - Atención de peticiones HTTP de los recordatorios de citas")
class NotificacionesHttpTest {

    private static final String BOTON_LEIDA = "Marcar como leído";

    private final NotificacionesControlador controlador =
            new NotificacionesControlador(DatosNotificaciones.servicioConRecordatoriosEnviados());

    private String atender(IntercambioFalso intercambio) throws IOException {
        NotificacionesHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    private String buzon() throws IOException {
        return atender(IntercambioFalso.get(NotificacionesHttp.RUTA_NOTIFICACIONES + "?paciente=" + PACIENTE));
    }

    @Test
    @DisplayName("GET sin paciente pide el identificador; con paciente, su buzón sin ningún botón de procesar")
    void accesoYBuzon() throws IOException {
        // Ejecutar
        String acceso = atender(IntercambioFalso.get(NotificacionesHttp.RUTA_NOTIFICACIONES));
        String buzon = buzon();
        // Comprobar
        assertAll(
                () -> assertTrue(acceso.contains("Consultar mis recordatorios")),
                () -> assertTrue(buzon.contains(CITA)),
                () -> assertTrue(buzon.contains(BOTON_LEIDA)),
                () -> assertTrue(buzon.contains("name=\"notificacion\" value=\"" + NOTIFICACION + "\"")),
                () -> assertFalse(buzon.contains("procesar")),
                () -> assertFalse(buzon.contains("Programar")));
    }

    @Test
    @DisplayName("un GET no cambia datos: ni el buzón ni un GET a la ruta de marcar como leído")
    void getNoCambiaDatos() throws IOException {
        // Ejecutar
        buzon();
        atender(IntercambioFalso.get(NotificacionesHttp.RUTA_MARCAR_LEIDA + "?paciente=" + PACIENTE
                + "&notificacion=" + NOTIFICACION));
        String despues = buzon();
        // Comprobar
        assertAll(
                () -> assertTrue(despues.contains("<td>Nuevo</td>")),
                () -> assertTrue(despues.contains(BOTON_LEIDA)));
    }

    @Test
    @DisplayName("POST marca el recordatorio como leído y quita su botón")
    void postMarcaComoLeida() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post(NotificacionesHttp.RUTA_MARCAR_LEIDA,
                "paciente=" + PACIENTE + "&notificacion=" + NOTIFICACION));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains(NotificacionesControlador.MARCADA_COMO_LEIDA)),
                () -> assertTrue(html.contains("<td>Leído</td>")),
                () -> assertFalse(html.contains(BOTON_LEIDA)));
    }

    @Test
    @DisplayName("GET con una cita muestra sus instrucciones; con una ajena, el error genérico")
    void instrucciones() throws IOException {
        // Ejecutar
        String propia = atender(IntercambioFalso.get(NotificacionesHttp.RUTA_NOTIFICACIONES + "?paciente=" + PACIENTE
                + "&cita=" + CITA));
        String ajena = atender(IntercambioFalso.get(NotificacionesHttp.RUTA_NOTIFICACIONES + "?paciente=" + PACIENTE
                + "&cita=" + DatosNotificaciones.CITA_AJENA));
        // Comprobar
        assertAll(
                () -> assertTrue(propia.contains("Instrucciones de preparación de la cita " + CITA)),
                () -> assertTrue(ajena.contains(NotificacionRecordatoriosServiceImpl.CITA_NO_ENCONTRADA)),
                () -> assertFalse(ajena.contains("Instrucciones de preparación de la cita")));
    }

    @Test
    @DisplayName("escapa el identificador del paciente que llega en la petición")
    void escapa() throws IOException {
        String html = atender(IntercambioFalso.get(NotificacionesHttp.RUTA_NOTIFICACIONES + "?paciente=%3Cb%3E"));
        assertAll(
                () -> assertFalse(html.contains("<b>")),
                () -> assertTrue(html.contains("&lt;b&gt;")));
    }
}

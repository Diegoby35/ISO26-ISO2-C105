package es.uclm.esi.iso2.cliente.web.administracion.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.citas.RespuestaCitas.TipoError;
import es.uclm.esi.iso2.servidor.administracion.citas.ResultadoCita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/** Tests de la vista HTML del CU25. */
@DisplayName("CU25 cliente - Vista HTML de citas")
class VistaCitasHtmlTest {

    private static final ResultadoCita CITA = new ResultadoCita("CITA-1", "PAC<1>", TipoCita.PRUEBA_DIAGNOSTICA,
            null, "SALA-RX-1", LocalDateTime.of(2026, 11, 18, 9, 30), EstadoCita.PROGRAMADA,
            "Cita programada correctamente");

    @Test
    @DisplayName("El panel tiene los formularios de programar, historial y consulta con el administrativo rellenado")
    void panel() {
        // Ejecutar
        String html = VistaCitasHtml.panel("ADMVO-1", null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"post\" action=\"/citas/programar\">")),
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/citas/historial\">")),
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/citas/detalle\">")),
                () -> assertTrue(html.contains("<option value=\"CONSULTA\">")),
                () -> assertTrue(html.contains("<option value=\"PRUEBA_DIAGNOSTICA\">")),
                () -> assertTrue(html.contains("type=\"datetime-local\"")),
                () -> assertTrue(html.contains("id=\"idAdministrativoProgramar\" name=\"idAdministrativo\" type=\"text\" value=\"ADMVO-1\"")),
                () -> assertTrue(html.contains("id=\"idPacienteHistorial\" name=\"idPaciente\"")),
                () -> assertFalse(html.contains("class=\"error\"")));
    }

    @Test
    @DisplayName("ERR: tras un error al programar, el panel lo muestra y conserva lo escrito escapado")
    void panelConError() {
        // Ejecutar
        String html = VistaCitasHtml.panel("ADMVO-1",
                new FormularioCita("\"PAC\"", "PRUEBA_DIAGNOSTICA", "", "SALA-1", "2026-11-18T09:30"),
                RespuestaCitas.error(TipoError.VALIDACION, "Falta <la sala>"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Revise los datos:</strong> Falta &lt;la sala&gt;")),
                () -> assertTrue(html.contains("value=\"&quot;PAC&quot;\"")),
                () -> assertTrue(html.contains("<option value=\"PRUEBA_DIAGNOSTICA\" selected>")),
                () -> assertTrue(html.contains("value=\"2026-11-18T09:30\"")));
    }

    @Test
    @DisplayName("Una cita se muestra con su aviso, sus datos escapados y sus tres acciones")
    void unaCita() {
        // Ejecutar
        String html = VistaCitasHtml.citas("ADMVO-1", "Cita programada", RespuestaCitas.correcta(CITA));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<h1>Cita programada</h1>")),
                () -> assertTrue(html.contains("role=\"status\">Cita programada correctamente")),
                () -> assertTrue(html.contains("PAC&lt;1&gt;")),
                () -> assertFalse(html.contains("PAC<1>")),
                () -> assertTrue(html.contains("18/11/2026 09:30")),
                () -> assertTrue(html.contains("PROGRAMADA")),
                () -> assertTrue(html.contains("action=\"/citas/reprogramar\"")),
                () -> assertFalse(html.contains("action=\"/citas/realizada\"")),
                () -> assertTrue(html.contains("action=\"/citas/cancelar\"")),
                () -> assertTrue(html.contains("<input type=\"hidden\" name=\"idCita\" value=\"CITA-1\">")),
                () -> assertTrue(html.contains("href=\"/citas/historial?idAdministrativo=ADMVO-1&amp;idPaciente=PAC%3C1%3E\"")));
    }

    @Test
    @DisplayName("VL: un historial vacío lo indica y uno de varias citas no muestra aviso")
    void historial() {
        // Ejecutar
        String vacio = VistaCitasHtml.citas("ADMVO-1", "Historial", RespuestaCitas.correcta(List.of()));
        String varias = VistaCitasHtml.citas("ADMVO-1", "Historial", RespuestaCitas.correcta(List.of(CITA, CITA)));
        // Comprobar
        assertAll(
                () -> assertTrue(vacio.contains("No hay citas.")),
                () -> assertFalse(varias.contains("role=\"status\"")),
                () -> assertEquals(2, varias.split("action=\"/citas/cancelar\"", -1).length - 1));
    }

    @Test
    @DisplayName("ERR: cada tipo de error tiene su título y un enlace para volver al panel")
    void errores() {
        // Ejecutar
        String permisos = VistaCitasHtml.citas("ADMVO-1", "x", RespuestaCitas.error(TipoError.PERMISOS, "No"));
        String datos = VistaCitasHtml.citas("ADMVO-1", "x", RespuestaCitas.error(TipoError.VALIDACION, "No"));
        String conflicto = VistaCitasHtml.citas("ADMVO-1", "x", RespuestaCitas.error(TipoError.CONFLICTO, "No"));
        // Comprobar
        assertAll(
                () -> assertTrue(permisos.contains("Sin permisos")),
                () -> assertTrue(datos.contains("Revise los datos")),
                () -> assertTrue(conflicto.contains("No se puede realizar la operación")),
                () -> assertTrue(conflicto.contains("href=\"/citas?idAdministrativo=ADMVO-1\"")));
    }
}

package es.uclm.esi.iso2.cliente.web.inicio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;

/** Tests de la página de inicio con el menú por actor (D-17). */
@DisplayName("Cliente web - Página de inicio")
class InicioHttpTest {

    @Test
    @DisplayName("La raíz muestra el menú con un apartado por actor y un enlace por caso de uso")
    void menu() throws IOException {
        // Preparar
        IntercambioFalso intercambio = IntercambioFalso.get("/");
        // Ejecutar
        InicioHttp.atender(intercambio);
        String html = intercambio.html();
        // Comprobar
        assertAll(
                () -> assertEquals(200, intercambio.getResponseCode()),
                () -> assertTrue(html.contains("<h2>Paciente (PAC-3)</h2>")),
                () -> assertTrue(html.contains("href=\"/mis-citas?idPaciente=PAC-3\"")),
                () -> assertTrue(html.contains("href=\"/confirmar-citas?idPaciente=PAC-3\"")),
                () -> assertTrue(html.contains("href=\"/cambiar-citas?idPaciente=PAC-3\"")),
                () -> assertTrue(html.contains("href=\"/cancelar-citas?idPaciente=PAC-3\"")),
                () -> assertTrue(html.contains("href=\"/historial-pruebas?idPaciente=PAC-3\"")),
                () -> assertTrue(html.contains("<h2>Médico (MED-1, MED-2)</h2>")),
                () -> assertTrue(html.contains("<h2>Administrativo (ADMVO-1)</h2>")),
                () -> assertTrue(html.contains("<h2>Administrador (ADMIN-1)</h2>")),
                () -> assertTrue(html.contains("href=\"/integraciones?idAdministrador=ADMIN-1\"")),
                () -> assertTrue(html.contains("CU36 - Gestionar la integración con los sistemas hospitalarios")),
                () -> assertTrue(html.contains("href=\"/incidencias-paciente?idPaciente=PAC-3\"")),
                () -> assertTrue(html.contains("href=\"/encuestas?idPaciente=PAC-3\"")),
                () -> assertTrue(html.contains("CU08 - Comunicar una incidencia")),
                () -> assertTrue(html.contains("href=\"/incidencias-admision?idAdministrativo=ADMVO-1\"")),
                () -> assertTrue(html.contains("CU08 - Incidencias comunicadas por los pacientes")),
                () -> assertTrue(html.contains("href=\"/notificaciones-citas?paciente=PAC-3\"")),
                () -> assertTrue(html.contains("CU05 - Recibir recordatorios de mis citas")),
                () -> assertTrue(html.contains("href=\"/avisos-informes?idPaciente=PAC-3\"")),
                () -> assertTrue(html.contains("CU06 - Ver los avisos de mis informes disponibles")),
                () -> assertTrue(html.contains("href=\"/solicitudes\"")),
                () -> assertTrue(html.contains("href=\"/agendas?idMedico=MED-1&amp;idAgenda=AG-RX-1\"")),
                () -> assertTrue(html.contains("href=\"/consulta-agendas?idMedico=MED-1\"")),
                () -> assertTrue(html.contains("href=\"/informes?idMedico=MED-1&amp;idCita=CITA-EJ-6\"")),
                () -> assertTrue(html.contains("href=\"/consulta-informes?idMedico=MED-1\"")),
                () -> assertTrue(html.contains("href=\"/realizacion?idMedico=MED-1&amp;idCita=CITA-EJ-4\"")),
                () -> assertTrue(html.contains("href=\"/pacientes?idAdministrativo=ADMVO-1\"")),
                () -> assertTrue(html.contains("href=\"/bajas?idAdministrativo=ADMVO-1\"")),
                () -> assertTrue(html.contains("href=\"/citas?idAdministrativo=ADMVO-1\"")),
                () -> assertTrue(html.contains("href=\"/cancelaciones?idAdministrativo=ADMVO-1&amp;idPaciente=PAC-2\"")),
                () -> assertTrue(html.contains("href=\"/agenda-diaria?idAdministrativo=ADMVO-1\"")),
                () -> assertTrue(html.contains("href=\"/lista-espera?idAdministrativo=ADMVO-1\"")),
                () -> assertTrue(html.contains("href=\"/informes-operativos?idAdministrativo=ADMVO-1\"")),
                () -> assertTrue(html.contains("href=\"/configuracion?idAdministrador=ADMIN-1\"")),
                () -> assertTrue(html.contains("href=\"/roles?idAdministrador=ADMIN-1\"")),
                () -> assertTrue(html.contains("href=\"/reportes-uso?idAdministrador=ADMIN-1\"")),
                () -> assertTrue(html.contains("href=\"/auditoria?idAdministrador=ADMIN-1&amp;idPaciente=PAC-1\"")));
    }

    @Test
    @DisplayName("ERR: una ruta desconocida responde 404 y escapa la ruta")
    void noEncontrada() throws IOException {
        // Preparar
        IntercambioFalso intercambio = IntercambioFalso.get("/no-existe%3Cb%3E");
        // Ejecutar
        InicioHttp.atender(intercambio);
        // Comprobar
        assertAll(
                () -> assertEquals(404, intercambio.getResponseCode()),
                () -> assertTrue(intercambio.html().contains("Página no encontrada")),
                () -> assertTrue(intercambio.html().contains("/no-existe&lt;b&gt;")),
                () -> assertFalse(intercambio.html().contains("<b>")));
    }
}

package es.uclm.esi.iso2.cliente.web.administracion.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;

/**
 * Tests de la atención de peticiones HTTP del CU25. Las peticiones se simulan con el HttpExchange falso
 * común; el servicio es el de la fábrica con datos de ejemplo y una fecha fija (16/11/2026).
 */
@DisplayName("CU25 cliente - Atención de peticiones HTTP de citas")
class CitasHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 16).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final CitasControlador controlador = new CitasControlador(
            FabricaGestionCitasAdmin.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), RELOJ));

    private String atender(IntercambioFalso intercambio) throws IOException {
        CitasHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET a la raíz muestra el panel, también si a /historial o /detalle le falta el administrativo")
    void panel() throws IOException {
        assertAll(
                () -> assertTrue(atender(IntercambioFalso.get("/citas")).contains("Programar una cita")),
                () -> assertTrue(atender(IntercambioFalso.get("/citas/historial?idPaciente=PAC-1"))
                        .contains("Programar una cita")),
                () -> assertTrue(atender(IntercambioFalso.get("/citas/detalle")).contains("Programar una cita")));
    }

    @Test
    @DisplayName("POST a /programar crea la cita y la muestra con sus acciones")
    void programar() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/citas/programar", "idAdministrativo=ADMVO-1&idPaciente=PAC-2"
                + "&tipoCita=CONSULTA&idDoctor=MED-2&idSalaOEquipo=&fechaHora=2026-11-20T11%3A00"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Cita programada correctamente")),
                () -> assertTrue(html.contains("20/11/2026 11:00")),
                () -> assertTrue(html.contains("action=\"/citas/reprogramar\"")));
    }

    @Test
    @DisplayName("ERR: POST a /programar con datos incompletos vuelve al panel con el error y lo escrito")
    void programarConError() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/citas/programar",
                "idAdministrativo=ADMVO-1&idPaciente=PAC-2&tipoCita=CONSULTA&fechaHora=2026-11-20T11%3A00"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Revise los datos")),
                () -> assertTrue(html.contains("requieren asignar obligatoriamente un doctor")),
                () -> assertTrue(html.contains("value=\"PAC-2\"")));
    }

    @Test
    @DisplayName("GET a /historial y /detalle consultan las citas del paciente de ejemplo")
    void consultas() throws IOException {
        // Ejecutar
        String historial = atender(IntercambioFalso.get("/citas/historial?idAdministrativo=ADMVO-1&idPaciente=PAC-1"));
        String detalle = atender(IntercambioFalso.get("/citas/detalle?idAdministrativo=ADMVO-1&idCita=CITA-EJ-2"));
        // Comprobar
        assertAll(
                () -> assertTrue(historial.contains("CITA-EJ-2") && historial.contains("CITA-EJ-3")),
                () -> assertTrue(historial.contains("REALIZADA")),
                () -> assertTrue(detalle.contains("<h1>Detalle de la cita</h1>")),
                () -> assertTrue(detalle.contains("18/11/2026 12:00")));
    }

    @Test
    @DisplayName("POST a /reprogramar cambia la cita; el administrativo ya no tiene /realizada (D-20)")
    void operaciones() throws IOException {
        // Ejecutar
        String reprogramada = atender(IntercambioFalso.post("/citas/reprogramar",
                "idAdministrativo=ADMVO-1&idCita=CITA-EJ-2&fechaHora=2026-11-19T08%3A15"));
        String realizada = atender(IntercambioFalso.post("/citas/realizada", "idAdministrativo=ADMVO-1&idCita=CITA-EJ-2"));
        // Comprobar
        assertAll(
                () -> assertTrue(reprogramada.contains("REPROGRAMADA") && reprogramada.contains("19/11/2026 08:15")),
                () -> assertFalse(realizada.contains("REALIZADA")));
    }

    @Test
    @DisplayName("ERR: los errores del servidor se muestran en la página")
    void errores() throws IOException {
        assertAll(
                () -> assertTrue(atender(IntercambioFalso.get("/citas/detalle?idAdministrativo=MED-1&idCita=CITA-EJ-2"))
                        .contains("Sin permisos")),
                () -> assertTrue(atender(IntercambioFalso.post("/citas/cancelar",
                        "idAdministrativo=ADMVO-1&idCita=CITA-EJ-3")).contains("No se puede realizar la operación")),
                () -> assertTrue(atender(IntercambioFalso.post("/citas/cancelar",
                        "idAdministrativo=ADMVO-1&idCita=NO-EXISTE")).contains("Revise los datos")));
    }
}

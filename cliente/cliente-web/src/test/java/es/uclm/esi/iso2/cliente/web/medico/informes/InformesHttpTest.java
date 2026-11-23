package es.uclm.esi.iso2.cliente.web.medico.informes;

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
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.medico.informes.FabricaCreacionInformes;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests de la atención de peticiones HTTP del CU18 con el servicio real de la fábrica y una fecha fija.
 * CITA-EJ-6 es una ecografía de PAC-1 (a cargo de MED-1) sin informe y CITA-EJ-7, una mamografía de PAC-2
 * (a cargo de MED-2) con el informe firmado.
 */
@DisplayName("CU18 cliente - Atención de peticiones HTTP de creación de informes")
class InformesHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 16).atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final String COMPLETO = "idMedico=MED-1&idCita=CITA-EJ-6&hallazgos=Vesicula+normal"
            + "&conclusion=Sin+litiasis&recomendaciones=Ninguna";

    private final InformesControlador controlador = new InformesControlador(FabricaCreacionInformes
            .crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                    new RealizacionRepositoryEnMemoria(), new InformeRepositoryEnMemoria(), RELOJ));

    private String atender(IntercambioFalso intercambio) throws IOException {
        InformesHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin médico o sin cita pide la prueba; con los dos muestra el formulario del informe")
    void get() throws IOException {
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(atender(IntercambioFalso.get("/informes")).contains("Abrir prueba")),
                () -> assertTrue(atender(IntercambioFalso.get("/informes?idCita=CITA-EJ-6")).contains("Abrir prueba")),
                () -> assertTrue(atender(IntercambioFalso.get("/informes?idMedico=MED-1&idCita=CITA-EJ-6"))
                        .contains("<h2>Nuevo informe</h2>")));
    }

    @Test
    @DisplayName("Guardar borrador lo crea la primera vez y lo actualiza después, con su aviso y el contenido guardado")
    void guardarBorrador() throws IOException {
        // Ejecutar
        String creado = atender(IntercambioFalso.post("/informes/guardar",
                "idMedico=MED-1&idCita=CITA-EJ-6&hallazgos=Primero&accion=borrador"));
        String html = atender(IntercambioFalso.post("/informes/guardar",
                "idMedico=MED-1&idCita=CITA-EJ-6&hallazgos=Vesicula+normal&accion=borrador"));
        // Comprobar
        assertAll(
                () -> assertTrue(creado.contains("Borrador creado (versión 1)")),
                () -> assertTrue(html.contains("Borrador guardado")),
                () -> assertFalse(html.contains("Borrador creado")),
                () -> assertTrue(html.contains("<h2>Borrador (versión 1)</h2>")),
                () -> assertTrue(html.contains(">Vesicula normal</textarea>")));
    }

    @Test
    @DisplayName("Guardar y firmar pide confirmación; solo al confirmar se firma y la solicitud pasa a INFORMADA")
    void firmarConConfirmacion() throws IOException {
        // Ejecutar
        String confirmacion = atender(IntercambioFalso.post("/informes/guardar", COMPLETO + "&accion=firmar"));
        String sinConfirmar = atender(IntercambioFalso.get("/informes?idMedico=MED-1&idCita=CITA-EJ-6"));
        String firmado = atender(IntercambioFalso.post("/informes/firmar", "idMedico=MED-1&idCita=CITA-EJ-6"));
        // Comprobar
        assertAll(
                () -> assertTrue(confirmacion.contains("Confirmar firma")),
                () -> assertTrue(confirmacion.contains("<li>Conclusión: Sin litiasis</li>")),
                () -> assertTrue(sinConfirmar.contains("<h2>Borrador (versión 1)</h2>")),
                () -> assertTrue(firmado.contains("Informe firmado (versión 1)")),
                () -> assertTrue(firmado.contains("Solicitud: INFORMADA")),
                () -> assertTrue(firmado.contains("Crear nueva versión")));
    }

    @Test
    @DisplayName("Las acciones solo cambian datos por POST: un GET a /firmar, /guardar o /nueva-version solo muestra la prueba")
    void accionesSoloPorPost() throws IOException {
        // Preparar
        atender(IntercambioFalso.post("/informes/guardar", COMPLETO + "&accion=borrador"));
        // Ejecutar
        String firmar = atender(IntercambioFalso.get("/informes/firmar?idMedico=MED-1&idCita=CITA-EJ-6"));
        String guardar = atender(IntercambioFalso.get("/informes/guardar?" + COMPLETO.replace("Ninguna", "Otra")));
        String nueva = atender(IntercambioFalso.get("/informes/nueva-version?idMedico=MED-2&idCita=CITA-EJ-7"));
        // Comprobar
        assertAll(
                () -> assertTrue(firmar.contains("<h2>Borrador (versión 1)</h2>")),
                () -> assertFalse(firmar.contains("Informe firmado")),
                () -> assertTrue(guardar.contains(">Ninguna</textarea>")),
                () -> assertFalse(nueva.contains("Borrador (versión 2)")));
    }

    @Test
    @DisplayName("ERR: firmar un borrador incompleto vuelve a la prueba con el error y sin firmar")
    void firmarIncompleto() throws IOException {
        // Preparar
        atender(IntercambioFalso.post("/informes/guardar", "idMedico=MED-1&idCita=CITA-EJ-6&hallazgos=Algo&accion=firmar"));
        // Ejecutar
        String html = atender(IntercambioFalso.post("/informes/firmar", "idMedico=MED-1&idCita=CITA-EJ-6"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<strong>Revise los datos:</strong> Para firmar")),
                () -> assertTrue(html.contains("<h2>Borrador (versión 1)</h2>")),
                () -> assertTrue(html.contains(">Algo</textarea>")));
    }

    @Test
    @DisplayName("Un informe firmado no se modifica: guardar da conflicto y se ofrece crear una nueva versión")
    void firmadoYNuevaVersion() throws IOException {
        // Ejecutar
        String modificar = atender(IntercambioFalso.post("/informes/guardar",
                "idMedico=MED-2&idCita=CITA-EJ-7&hallazgos=Otro&accion=borrador"));
        String nueva = atender(IntercambioFalso.post("/informes/nueva-version", "idMedico=MED-2&idCita=CITA-EJ-7"));
        String otraVez = atender(IntercambioFalso.post("/informes/nueva-version", "idMedico=MED-2&idCita=CITA-EJ-7"));
        // Comprobar
        assertAll(
                () -> assertTrue(modificar.contains("<strong>No se puede realizar la operación:</strong> Un informe firmado")),
                () -> assertTrue(modificar.contains("action=\"/informes/nueva-version\"")),
                () -> assertTrue(nueva.contains("Nueva versión creada en borrador (versión 2)")),
                () -> assertTrue(nueva.contains("<h2>Borrador (versión 2)</h2>")),
                () -> assertTrue(nueva.contains("<h3>Versión 1 · firmada")),
                () -> assertTrue(otraVez.contains("Solo se puede crear una nueva versión de un informe firmado")));
    }

    @Test
    @DisplayName("ERR: sin permisos sobre la prueba solo se muestra el error, sin formulario")
    void sinPermisos() throws IOException {
        // Ejecutar
        String ajena = atender(IntercambioFalso.post("/informes/guardar", COMPLETO.replace("MED-1", "MED-2")
                + "&accion=borrador"));
        String abrir = atender(IntercambioFalso.get("/informes?idMedico=ADMVO-1&idCita=CITA-EJ-6"));
        // Comprobar
        assertAll(
                () -> assertTrue(ajena.contains("Sin permisos")),
                () -> assertFalse(ajena.contains("<form")),
                () -> assertTrue(abrir.contains("Sin permisos")));
    }
}

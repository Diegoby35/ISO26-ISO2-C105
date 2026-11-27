package es.uclm.esi.iso2.cliente.web.medico.realizacion;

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
import es.uclm.esi.iso2.servidor.medico.realizacion.FabricaRegistroRealizacion;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests de la atención de peticiones HTTP del CU20 con el servicio real de la fábrica y una fecha fija.
 * Con hoy = 16/11/2026, CITA-EJ-4 (radiografía, sin requisitos) y CITA-EJ-5 (TAC, con preparación y
 * consentimiento) están citadas ayer, 15/11, y pendientes de registrar.
 */
@DisplayName("CU20 cliente - Atención de peticiones HTTP del registro de realización")
class RealizacionHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 16).atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final RealizacionControlador controlador = new RealizacionControlador(FabricaRegistroRealizacion
            .crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                    new RealizacionRepositoryEnMemoria(), RELOJ));

    private String atender(IntercambioFalso intercambio) throws IOException {
        RealizacionHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin médico o sin cita muestra el formulario para abrirla")
    void getSinCita() throws IOException {
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(atender(IntercambioFalso.get("/realizacion")).contains("Abrir cita")),
                () -> assertTrue(atender(IntercambioFalso.get("/realizacion?idMedico=MED-1")).contains("Abrir cita")));
    }

    @Test
    @DisplayName("GET con médico y cita muestra la prueba con las casillas que exige; un POST fuera de /registrar no registra")
    void getConCita() throws IOException {
        // Ejecutar
        String tac = atender(IntercambioFalso.get("/realizacion?idMedico=MED-2&idCita=CITA-EJ-5"));
        String postRaiz = atender(IntercambioFalso.post("/realizacion",
                "idMedico=MED-1&idCita=CITA-EJ-4&fechaHora=2026-11-15T09%3A20"));
        // Comprobar
        assertAll(
                () -> assertTrue(postRaiz.contains("Cita: PROGRAMADA")),
                () -> assertTrue(tac.contains("Prueba de la cita CITA-EJ-5")),
                () -> assertTrue(tac.contains("name=\"preparacion\"")),
                () -> assertTrue(tac.contains("name=\"consentimiento\"")));
    }

    @Test
    @DisplayName("POST a /registrar guarda la realización y muestra la cita realizada")
    void registrar() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/realizacion/registrar",
                "idMedico=MED-1&idCita=CITA-EJ-4&fechaHora=2026-11-15T09%3A20&observaciones=Paciente+colaborador"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Realización registrada correctamente")),
                () -> assertTrue(html.contains("Cita: REALIZADA · Solicitud: REALIZADA")),
                () -> assertTrue(html.contains("<li>Observaciones: Paciente colaborador</li>")));
    }

    @Test
    @DisplayName("ERR: si falta una confirmación vuelve al formulario con el error y lo escrito")
    void faltaConfirmacion() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/realizacion/registrar",
                "idMedico=MED-1&idCita=CITA-EJ-5&fechaHora=2026-11-15T10%3A30&observaciones=Nota&preparacion=si"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Revise los datos")),
                () -> assertTrue(html.contains("consentimiento informado")),
                () -> assertTrue(html.contains("value=\"2026-11-15T10:30\"")),
                () -> assertTrue(html.contains(">Nota</textarea>")),
                () -> assertTrue(html.contains("value=\"si\" style=\"width:auto\" checked")));
    }

    @Test
    @DisplayName("ERR: sin permisos o con una cita que no existe, solo se muestra el error")
    void errores() throws IOException {
        // Ejecutar
        String permisos = atender(IntercambioFalso.post("/realizacion/registrar",
                "idMedico=ADMVO-1&idCita=CITA-EJ-4&fechaHora=2026-11-15T09%3A20"));
        String noExiste = atender(IntercambioFalso.get("/realizacion?idMedico=MED-1&idCita=CITA-NO"));
        // Comprobar
        assertAll(
                () -> assertTrue(permisos.contains("Sin permisos")),
                () -> assertFalse(permisos.contains("<form")),
                () -> assertTrue(noExiste.contains("Revise los datos")));
    }

    @Test
    @DisplayName("ERR: registrar dos veces la misma cita muestra el conflicto y lo ya registrado")
    void dosVeces() throws IOException {
        // Preparar
        String cuerpo = "idMedico=MED-1&idCita=CITA-EJ-4&fechaHora=2026-11-15T09%3A20";
        atender(IntercambioFalso.post("/realizacion/registrar", cuerpo));
        // Ejecutar
        String html = atender(IntercambioFalso.post("/realizacion/registrar", cuerpo));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("No se puede realizar la operación")),
                () -> assertTrue(html.contains("Realización registrada</h2>")));
    }
}

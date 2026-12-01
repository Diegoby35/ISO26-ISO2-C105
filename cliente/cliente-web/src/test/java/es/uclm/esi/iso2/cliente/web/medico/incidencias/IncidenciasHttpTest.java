package es.uclm.esi.iso2.cliente.web.medico.incidencias;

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
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.medico.incidencias.FabricaRegistroIncidencias;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests de la atención de peticiones HTTP del CU21 con el servicio real de la fábrica y una fecha fija. Con hoy =
 * 30/11/2026, CITA-EJ-21A (ecografía de ayer) admite incidencias, CITA-EJ-21B es de mañana y CITA-EJ-21C está
 * cancelada.
 */
@DisplayName("CU21 cliente - Atención de peticiones HTTP del registro de incidencias")
class IncidenciasHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 30).atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final String REGISTRAR = "idMedico=MED-2&idCita=CITA-EJ-21A&tipo=PACIENTE&gravedad=GRAVE"
            + "&descripcion=Mareo+durante+la+prueba&claveEnvio=ENVIO-1";

    private final IncidenciaRepositoryEnMemoria incidencias = new IncidenciaRepositoryEnMemoria();
    private final IncidenciasControlador controlador = new IncidenciasControlador(FabricaRegistroIncidencias
            .crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                    incidencias, RELOJ, CatalogoPruebasEnMemoria.conDatosDeEjemplo()));

    private String atender(IntercambioFalso intercambio) throws IOException {
        IncidenciasHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin médico o sin cita muestra el formulario para abrir la prueba")
    void getSinPrueba() throws IOException {
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(atender(IntercambioFalso.get("/incidencias")).contains("Abrir prueba")),
                () -> assertTrue(atender(IntercambioFalso.get("/incidencias?idMedico=MED-1")).contains("Abrir prueba")));
    }

    @Test
    @DisplayName("GET con médico y cita muestra la prueba, su incidencia y el formulario; un POST fuera de /registrar no registra")
    void getConPrueba() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/incidencias?idMedico=MED-1&idCita=CITA-EJ-21A"));
        String postRaiz = atender(IntercambioFalso.post("/incidencias", REGISTRAR));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Ecografía abdominal")),
                () -> assertTrue(html.contains("calibración del ecógrafo")),
                () -> assertTrue(html.contains("action=\"/incidencias/registrar\"")),
                () -> assertFalse(html.contains("Incidencia registrada correctamente")),
                () -> assertFalse(postRaiz.contains("Mareo durante la prueba")));
    }

    @Test
    @DisplayName("POST correcto redirige (303) a la prueba con el aviso, y la prueba ya muestra la incidencia")
    void postCorrecto() throws IOException {
        // Preparar
        IntercambioFalso post = IntercambioFalso.post("/incidencias/registrar", REGISTRAR);
        // Ejecutar
        IncidenciasHttp.atender(post, controlador);
        String destino = post.getResponseHeaders().getFirst("Location");
        String html = atender(IntercambioFalso.get(destino));
        // Comprobar
        assertAll(
                () -> assertEquals(303, post.getResponseCode()),
                () -> assertEquals("/incidencias?idMedico=MED-2&idCita=CITA-EJ-21A&registrada=si", destino),
                () -> assertTrue(html.contains("Incidencia registrada correctamente")),
                () -> assertTrue(html.contains("Mareo durante la prueba")),
                () -> assertTrue(html.contains("<td>MED-2</td>")));
    }

    @Test
    @DisplayName("Un doble clic (el mismo formulario dos veces) solo registra una incidencia y explica el segundo envío")
    void dobleEnvio() throws IOException {
        // Preparar: CITA-EJ-21A ya trae una incidencia de ejemplo
        int antes = incidencias.buscarPorCita("CITA-EJ-21A").size();
        IncidenciasHttp.atender(IntercambioFalso.post("/incidencias/registrar", REGISTRAR), controlador);
        // Ejecutar
        String segundo = atender(IntercambioFalso.post("/incidencias/registrar", REGISTRAR));
        // Comprobar: se cuenta en el repositorio, no en el texto de la página
        assertAll(
                () -> assertTrue(segundo.contains(
                        "Esta incidencia ya se había registrado: el formulario se envió dos veces")),
                () -> assertEquals(antes + 1, incidencias.buscarPorCita("CITA-EJ-21A").size()));
    }

    @Test
    @DisplayName("POST con datos incorrectos vuelve a la prueba con el error y lo escrito")
    void postConError() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/incidencias/registrar",
                "idMedico=MED-1&idCita=CITA-EJ-21A&tipo=TECNICA&gravedad=&descripcion=Texto+escrito"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Indique la gravedad de la incidencia")),
                () -> assertTrue(html.contains(">Texto escrito</textarea>")),
                () -> assertTrue(html.contains("<option value=\"TECNICA\" selected>")));
    }

    @Test
    @DisplayName("POST sobre una cita de mañana o cancelada muestra el conflicto y el motivo, sin formulario")
    void postSinAdmitir() throws IOException {
        // Ejecutar
        String futura = atender(IntercambioFalso.post("/incidencias/registrar",
                "idMedico=MED-1&idCita=CITA-EJ-21B&tipo=TECNICA&gravedad=LEVE&descripcion=Algo&claveEnvio=ENVIO-2"));
        String cancelada = atender(IntercambioFalso.get("/incidencias?idMedico=MED-1&idCita=CITA-EJ-21C"));
        // Comprobar
        assertAll(
                () -> assertTrue(futura.contains("No se puede realizar la operación")),
                () -> assertTrue(futura.contains("La prueba todavía no ha empezado")),
                () -> assertFalse(futura.contains("action=\"/incidencias/registrar\"")),
                () -> assertTrue(cancelada.contains("La cita está cancelada")));
    }

    @Test
    @DisplayName("POST sin permisos o con una cita inexistente muestra solo el error")
    void postSinPrueba() throws IOException {
        // Ejecutar
        String sinPermiso = atender(IntercambioFalso.post("/incidencias/registrar",
                "idMedico=ADMVO-1&idCita=CITA-EJ-21A&tipo=TECNICA&gravedad=LEVE&descripcion=Algo"));
        String inexistente = atender(IntercambioFalso.post("/incidencias/registrar",
                "idMedico=MED-1&idCita=NO-EXISTE&tipo=TECNICA&gravedad=LEVE&descripcion=Algo&claveEnvio=ENVIO-3"));
        // Comprobar
        assertAll(
                () -> assertTrue(sinPermiso.contains("Sin permisos")),
                () -> assertTrue(inexistente.contains("asociada a una cita existente")),
                () -> assertTrue(inexistente.contains("Abrir otra prueba")));
    }
}

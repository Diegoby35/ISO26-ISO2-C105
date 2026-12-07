package es.uclm.esi.iso2.cliente.web.administrador.actividad;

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
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.administrador.actividad.FabricaAuditoriaSistema;

/**
 * Tests de la atención de peticiones HTTP del CU34, con el {@code HttpExchange} falso común y el servicio
 * real de la fábrica con una fecha fija (03/12/2026).
 */
@DisplayName("CU34 cliente - Atención de peticiones HTTP de la auditoría del sistema")
class ActividadHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 3).atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final ActividadControlador controlador = new ActividadControlador(
            FabricaAuditoriaSistema.crearConDatosDeEjemplo(new EventoSistemaRepositoryEnMemoria(), RELOJ));

    private IntercambioFalso atender(IntercambioFalso intercambio) throws IOException {
        ActividadHttp.atender(intercambio, controlador);
        return intercambio;
    }

    @Test
    @DisplayName("GET sin administrador muestra solo el formulario")
    void formulario() throws IOException {
        // Ejecutar
        IntercambioFalso sinNada = atender(IntercambioFalso.get("/actividad"));
        // Comprobar
        assertAll(
                () -> assertEquals(200, sinNada.getResponseCode()),
                () -> assertEquals("text/html; charset=utf-8", sinNada.getResponseHeaders().getFirst("Content-Type")),
                () -> assertTrue(sinNada.html().contains("Consultar eventos")),
                () -> assertFalse(sinNada.html().contains("<table>")));
    }

    @Test
    @DisplayName("GET con administrador y sin filtros muestra todos los eventos, con las anomalías")
    void todosLosEventos() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/actividad?idAdministrador=ADMIN-1")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("7 eventos, de ellos 2 denegados y 0 fallidos.")),
                () -> assertTrue(html.contains("Credenciales no válidas")));
    }

    @Test
    @DisplayName("GET con usuario, fechas y tipo filtra los eventos")
    void filtros() throws IOException {
        // Ejecutar
        String porUsuario = atender(IntercambioFalso.get("/actividad?idAdministrador=ADMIN-1&idUsuario=MED-2")).html();
        String porTipo = atender(IntercambioFalso.get(
                "/actividad?idAdministrador=ADMIN-1&tipo=INICIO_SESION&desde=2026-12-01&hasta=2026-12-02")).html();
        // Comprobar: el 01/12 solo hay un inicio de sesión fallido de MED-2 y el 02/12, el de ADMVO-1
        assertAll(
                () -> assertTrue(porUsuario.contains("2 eventos, de ellos 2 denegados y 0 fallidos.")),
                () -> assertTrue(porTipo.contains("2 eventos, de ellos 1 denegados y 0 fallidos.")),
                () -> assertTrue(porTipo.contains("<option value=\"INICIO_SESION\" selected>")));
    }

    @Test
    @DisplayName("Cada consulta queda registrada y aparece en la siguiente")
    void consultaRegistrada() throws IOException {
        // Ejecutar
        atender(IntercambioFalso.get("/actividad?idAdministrador=ADMIN-1"));
        String html = atender(IntercambioFalso.get(
                "/actividad?idAdministrador=ADMIN-1&tipo=CONSULTA_AUDITORIA&idUsuario=ADMIN-1")).html();
        // Comprobar
        assertTrue(html.contains("<td>CU34</td><td>Consulta de 7 eventos</td><td>CORRECTO</td>"));
    }

    @Test
    @DisplayName("ERR: los errores del servidor se muestran en la página")
    void errores() throws IOException {
        // Ejecutar
        String sinPermisos = atender(IntercambioFalso.get("/actividad?idAdministrador=MED-1")).html();
        String fechas = atender(IntercambioFalso.get(
                "/actividad?idAdministrador=ADMIN-1&desde=2026-12-03&hasta=2026-12-01")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(sinPermisos.contains("Sin permisos")),
                () -> assertTrue(fechas.contains("Revise los datos")));
    }
}

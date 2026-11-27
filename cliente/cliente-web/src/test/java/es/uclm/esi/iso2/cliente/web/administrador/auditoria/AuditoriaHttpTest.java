package es.uclm.esi.iso2.cliente.web.administrador.auditoria;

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
import es.uclm.esi.iso2.servidor.administrador.auditoria.FabricaAuditoriaAccesos;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;

/**
 * Tests de la atención de peticiones HTTP del CU35, con el {@code HttpExchange} falso común y el servicio
 * real de la fábrica con una fecha fija.
 */
@DisplayName("CU35 cliente - Atención de peticiones HTTP de la auditoría")
class AuditoriaHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 23).atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final AuditoriaControlador controlador = new AuditoriaControlador(
            FabricaAuditoriaAccesos.crearConDatosDeEjemplo(new AccesoClinicoRepositoryEnMemoria(), RELOJ));

    private IntercambioFalso atender(IntercambioFalso intercambio) throws IOException {
        AuditoriaHttp.atender(intercambio, controlador);
        return intercambio;
    }

    @Test
    @DisplayName("GET sin administrador o sin paciente muestra solo el formulario")
    void formulario() throws IOException {
        // Ejecutar
        IntercambioFalso sinNada = atender(IntercambioFalso.get("/auditoria"));
        IntercambioFalso sinPaciente = atender(IntercambioFalso.get("/auditoria?idAdministrador=ADMIN-1"));
        // Comprobar
        assertAll(
                () -> assertEquals(200, sinNada.getResponseCode()),
                () -> assertEquals("text/html; charset=utf-8", sinNada.getResponseHeaders().getFirst("Content-Type")),
                () -> assertTrue(sinNada.html().contains("Consultar accesos")),
                () -> assertFalse(sinPaciente.html().contains("<table>")));
    }

    @Test
    @DisplayName("GET con administrador y paciente muestra sus accesos, con el denegado")
    void accesosDelPaciente() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("4 accesos, de ellos 1 denegados.")),
                () -> assertTrue(html.contains("DENEGADO")));
    }

    @Test
    @DisplayName("GET con un rango de fechas filtra los accesos")
    void filtroPorFechas() throws IOException {
        // Ejecutar: el 20/11 solo está la creación de la solicitud por MED-1
        String html = atender(IntercambioFalso.get(
                "/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1&desde=2026-11-20&hasta=2026-11-20")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("1 accesos, de ellos 0 denegados.")),
                () -> assertTrue(html.contains("<td>CU11</td>")));
    }

    @Test
    @DisplayName("ERR: los errores del servidor se muestran en la página")
    void errores() throws IOException {
        // Ejecutar
        String sinPermisos = atender(IntercambioFalso.get("/auditoria?idAdministrador=MED-1&idPaciente=PAC-1")).html();
        String fechas = atender(IntercambioFalso.get(
                "/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1&desde=2026-11-30&hasta=2026-11-01")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(sinPermisos.contains("Sin permisos")),
                () -> assertTrue(fechas.contains("Revise los datos")));
    }
}

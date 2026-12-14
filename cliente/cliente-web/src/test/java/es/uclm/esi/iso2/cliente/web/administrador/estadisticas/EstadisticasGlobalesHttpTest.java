package es.uclm.esi.iso2.cliente.web.administrador.estadisticas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.FabricaEstadisticasGlobales;

@DisplayName("CU37 cliente - Atención HTTP de estadísticas globales")
class EstadisticasGlobalesHttpTest {

    private static final Clock RELOJ = Clock.fixed(
            LocalDate.of(2026, 12, 13).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final EstadisticasGlobalesControlador controlador = new EstadisticasGlobalesControlador(
            FabricaEstadisticasGlobales.crearConDatosDeEjemplo(RELOJ));

    private IntercambioFalso atender(String uri) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.get(uri);
        EstadisticasGlobalesHttp.atender(intercambio, controlador);
        return intercambio;
    }

    @Test
    @DisplayName("GET sin administrador muestra el formulario y con administrador presenta las gráficas")
    void consulta() throws IOException {
        // Ejecutar
        IntercambioFalso formulario = atender("/estadisticas-globales");
        IntercambioFalso panel = atender("/estadisticas-globales?idAdministrador=ADMIN-1");

        // Comprobar
        assertAll(
                () -> assertEquals(200, formulario.getResponseCode()),
                () -> assertTrue(formulario.html().contains("Consultar estadísticas")),
                () -> assertEquals(200, panel.getResponseCode()),
                () -> assertTrue(panel.html().contains("Tendencia mensual")),
                () -> assertTrue(panel.html().contains("<progress")));
    }

    @Test
    @DisplayName("GET con usuario sin permisos muestra un error en HTML")
    void sinPermisos() throws IOException {
        // Ejecutar
        String html = atender("/estadisticas-globales?idAdministrador=MED-1").html();

        // Comprobar
        assertTrue(html.contains("Sin permisos"));
        assertTrue(html.contains("Volver a consultar"));
    }
}

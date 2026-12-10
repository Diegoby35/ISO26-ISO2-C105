package es.uclm.esi.iso2.cliente.web.medico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.medico.estadisticas.FabricaEstadisticasSolicitudes;

@DisplayName("CU22 cliente - Atención de peticiones HTTP de las estadísticas de solicitudes")
class EstadisticasSolicitudesHttpTest {

    private static final String FILTROS = "?idMedico=MED-1&desde=2026-10-01&hasta=2026-12-09";

    private final EstadisticasSolicitudesControlador controlador = new EstadisticasSolicitudesControlador(
            FabricaEstadisticasSolicitudes.crearConDatosDeEjemplo(Clock.fixed(Instant.parse("2026-12-09T08:00:00Z"),
                    ZoneOffset.UTC)));

    private IntercambioFalso atender(String uri) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.get(uri);
        EstadisticasSolicitudesHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio;
    }

    @Test
    @DisplayName("GET sin médico o sin periodo muestra solo el formulario con los tipos del catálogo")
    void formulario() throws IOException {
        // Ejecutar
        String vacio = atender(EstadisticasSolicitudesHttp.RUTA_ESTADISTICAS).html();
        String sinPeriodo = atender(EstadisticasSolicitudesHttp.RUTA_ESTADISTICAS + "?idMedico=MED-1").html();

        // Comprobar
        assertAll(
                () -> assertTrue(vacio.contains("Ver estadísticas")),
                () -> assertTrue(vacio.contains("<option value=\"ECO-ABD\">")),
                () -> assertFalse(vacio.contains("Mis solicitudes por estado")),
                () -> assertTrue(sinPeriodo.contains("value=\"MED-1\"")),
                () -> assertFalse(sinPeriodo.contains("Revise los datos")));
    }

    @Test
    @DisplayName("GET con periodo muestra las estadísticas; con filtros inválidos o sin permiso, el error")
    void estadisticasYErrores() throws IOException {
        // Ejecutar
        String estadisticas = atender(EstadisticasSolicitudesHttp.RUTA_ESTADISTICAS + FILTROS).html();
        String alReves = atender(EstadisticasSolicitudesHttp.RUTA_ESTADISTICAS
                + "?idMedico=MED-1&desde=2026-12-09&hasta=2026-12-01").html();
        String prioridad = atender(EstadisticasSolicitudesHttp.RUTA_ESTADISTICAS + FILTROS + "&prioridad=ALTA").html();
        String administrativo = atender(EstadisticasSolicitudesHttp.RUTA_ESTADISTICAS
                + "?idMedico=ADMVO-1&desde=2026-12-01&hasta=2026-12-09").html();

        // Comprobar
        assertAll(
                () -> assertTrue(estadisticas.contains("Mis solicitudes por estado")),
                () -> assertTrue(estadisticas.contains("Adherencia al seguimiento")),
                () -> assertFalse(estadisticas.contains("PAC-")),
                () -> assertFalse(estadisticas.contains("Indicación de ejemplo")),
                () -> assertTrue(alReves.contains("Revise los datos")),
                () -> assertTrue(prioridad.contains("Revise los datos")),
                () -> assertTrue(administrativo.contains("Sin permisos")));
    }

    @Test
    @DisplayName("GET de exportar devuelve un CSV descargable; con error vuelve a la página")
    void exportar() throws IOException {
        // Ejecutar
        IntercambioFalso csv = atender(EstadisticasSolicitudesHttp.RUTA_EXPORTAR + FILTROS);
        IntercambioFalso conError = atender(EstadisticasSolicitudesHttp.RUTA_EXPORTAR
                + "?idMedico=ADMVO-1&desde=2026-12-01&hasta=2026-12-09");

        // Comprobar
        assertAll(
                () -> assertEquals("text/csv; charset=utf-8", csv.getResponseHeaders().getFirst("Content-Type")),
                () -> assertEquals("attachment; filename=\"estadisticas-solicitudes_2026-10-01_2026-12-09.csv\"",
                        csv.getResponseHeaders().getFirst("Content-Disposition")),
                () -> assertTrue(csv.html().startsWith("﻿Estadísticas de solicitudes;")),
                () -> assertFalse(csv.html().contains("PAC-")),
                () -> assertTrue(conError.html().contains("Sin permisos")));
    }
}

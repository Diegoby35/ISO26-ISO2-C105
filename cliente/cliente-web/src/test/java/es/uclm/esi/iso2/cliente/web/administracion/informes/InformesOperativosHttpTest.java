package es.uclm.esi.iso2.cliente.web.administracion.informes;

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
import es.uclm.esi.iso2.servidor.administracion.informes.FabricaInformesOperativos;

@DisplayName("CU31 cliente - Atención de peticiones HTTP de los informes operativos")
class InformesOperativosHttpTest {

    private static final String FILTROS = "?idAdministrativo=ADMVO-1&desde=2026-12-01&hasta=2026-12-15";

    private final InformesOperativosControlador controlador = new InformesOperativosControlador(
            FabricaInformesOperativos.crearConDatosDeEjemplo(Clock.fixed(Instant.parse("2026-12-09T08:00:00Z"),
                    ZoneOffset.UTC)));

    private IntercambioFalso atender(String uri) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.get(uri);
        InformesOperativosHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio;
    }

    @Test
    @DisplayName("GET sin administrativo o sin periodo muestra solo el formulario")
    void formulario() throws IOException {
        // Ejecutar
        String vacio = atender(InformesOperativosHttp.RUTA_INFORMES).html();
        String sinPeriodo = atender(InformesOperativosHttp.RUTA_INFORMES + "?idAdministrativo=ADMVO-1").html();
        // Comprobar
        assertAll(
                () -> assertTrue(vacio.contains("Generar informe")),
                () -> assertFalse(vacio.contains("Carga de trabajo")),
                () -> assertTrue(sinPeriodo.contains("value=\"ADMVO-1\"")),
                () -> assertFalse(sinPeriodo.contains("Revise los datos")));
    }

    @Test
    @DisplayName("GET con periodo genera el informe; con filtros inválidos o sin permiso muestra el error")
    void informeYErrores() throws IOException {
        // Ejecutar
        String informe = atender(InformesOperativosHttp.RUTA_INFORMES + FILTROS).html();
        String alReves = atender(InformesOperativosHttp.RUTA_INFORMES
                + "?idAdministrativo=ADMVO-1&desde=2026-12-15&hasta=2026-12-01").html();
        String medico = atender(InformesOperativosHttp.RUTA_INFORMES
                + "?idAdministrativo=MED-1&desde=2026-12-01&hasta=2026-12-15").html();
        // Comprobar
        assertAll(
                () -> assertTrue(informe.contains("Carga de trabajo por médico")),
                () -> assertTrue(informe.contains("SALA-ECO-1")),
                () -> assertFalse(informe.contains("PAC-")),
                () -> assertFalse(informe.contains("Descripción interna")),
                () -> assertTrue(alReves.contains("Revise los datos")),
                () -> assertTrue(medico.contains("Sin permisos")));
    }

    @Test
    @DisplayName("GET de exportar devuelve un CSV descargable; con error vuelve a la página")
    void exportar() throws IOException {
        // Ejecutar
        IntercambioFalso csv = atender(InformesOperativosHttp.RUTA_EXPORTAR + FILTROS);
        IntercambioFalso conError = atender(InformesOperativosHttp.RUTA_EXPORTAR
                + "?idAdministrativo=MED-1&desde=2026-12-01&hasta=2026-12-15");
        // Comprobar
        assertAll(
                () -> assertEquals("text/csv; charset=utf-8", csv.getResponseHeaders().getFirst("Content-Type")),
                () -> assertEquals("attachment; filename=\"informe-operativo_2026-12-01_2026-12-15.csv\"",
                        csv.getResponseHeaders().getFirst("Content-Disposition")),
                () -> assertTrue(csv.html().startsWith("﻿Informe operativo;")),
                () -> assertFalse(csv.html().contains("PAC-")),
                () -> assertTrue(conError.html().contains("Sin permisos")));
    }
}

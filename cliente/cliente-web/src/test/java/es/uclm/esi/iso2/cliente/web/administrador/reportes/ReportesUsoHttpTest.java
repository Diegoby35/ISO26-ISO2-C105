package es.uclm.esi.iso2.cliente.web.administrador.reportes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.reportes.FabricaReportesUso;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;

@DisplayName("CU38 cliente - Atención de peticiones HTTP de los reportes de uso")
class ReportesUsoHttpTest {

    /** Hoy es el 13/12/2026: el último mes es noviembre. */
    private static final Clock RELOJ = Clock.fixed(LocalDate.of(2026, 12, 13).atTime(9, 0).toInstant(ZoneOffset.UTC),
            ZoneOffset.UTC);
    private static final String FILTROS = "?idAdministrador=ADMIN-1&periodo=ultimo-mes";

    private final ReportesUsoControlador controlador;

    ReportesUsoHttpTest() {
        EventoSistemaRepositoryEnMemoria eventos = new EventoSistemaRepositoryEnMemoria();
        AccesoClinicoRepositoryEnMemoria accesos = new AccesoClinicoRepositoryEnMemoria();
        eventos.anadir(new EventoSistema("E1", LocalDateTime.of(2026, 11, 20, 8, 0), "MED-1",
                TipoEventoSistema.INICIO_SESION, "SSO", "", ResultadoEvento.CORRECTO));
        accesos.anadir(new AccesoClinico("A1", LocalDateTime.of(2026, 11, 20, 9, 0), "CU11", "MED-1", "PAC-1",
                TipoRecursoClinico.CITA, null, OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO));
        controlador = new ReportesUsoControlador(FabricaReportesUso.crearConDatosDeEjemplo(eventos, accesos,
                new RegistroActividad(eventos, RELOJ), RELOJ), RELOJ);
    }

    private IntercambioFalso atender(String uri) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.get(uri);
        ReportesUsoHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio;
    }

    @Test
    @DisplayName("GET sin administrador o sin periodo muestra solo el formulario")
    void formulario() throws IOException {
        String vacio = atender(ReportesUsoHttp.RUTA_REPORTES).html();
        String sinPeriodo = atender(ReportesUsoHttp.RUTA_REPORTES + "?idAdministrador=ADMIN-1").html();
        assertAll(
                () -> assertTrue(vacio.contains("Ver reporte")),
                () -> assertFalse(vacio.contains("Uso por tipo de usuario")),
                () -> assertTrue(sinPeriodo.contains("value=\"ADMIN-1\"")),
                () -> assertTrue(sinPeriodo.contains("histórico")));
    }

    @Test
    @DisplayName("GET con periodo muestra el reporte; sin permiso o con un periodo no válido, el error")
    void reporteYErrores() throws IOException {
        String reporte = atender(ReportesUsoHttp.RUTA_REPORTES + FILTROS).html();
        String medico = atender(ReportesUsoHttp.RUTA_REPORTES + "?idAdministrador=MED-1&periodo=ultimo-mes").html();
        String hoy = atender(ReportesUsoHttp.RUTA_REPORTES
                + "?idAdministrador=ADMIN-1&periodo=personalizado&desde=2026-12-01&hasta=2026-12-13").html();
        assertAll(
                () -> assertTrue(reporte.contains("Periodo del 01/11/2026 al 30/11/2026 (30 días)")),
                () -> assertTrue(reporte.contains("<td>CU11</td>")),
                () -> assertTrue(reporte.contains("reportes-uso/descargar?idAdministrador=ADMIN-1&amp;periodo=ultimo-mes")),
                () -> assertFalse(reporte.contains("PAC-1")),
                () -> assertFalse(reporte.contains("MED-1")),
                () -> assertTrue(medico.contains("Sin permiso")),
                () -> assertTrue(hoy.contains("Datos no válidos")),
                () -> assertTrue(hoy.contains("como muy tarde ayer")));
    }

    @Test
    @DisplayName("GET de descargar devuelve el CSV o el PDF como fichero adjunto")
    void descargar() throws IOException {
        IntercambioFalso csv = atender(ReportesUsoHttp.RUTA_DESCARGAR + FILTROS + "&formato=csv");
        IntercambioFalso pdf = atender(ReportesUsoHttp.RUTA_DESCARGAR + FILTROS + "&tipoUsuario=MEDICO&formato=pdf");
        assertAll(
                () -> assertEquals("text/csv; charset=utf-8", csv.getResponseHeaders().getFirst("Content-Type")),
                () -> assertEquals("attachment; filename=\"reporte-uso_2026-11-01_2026-11-30.csv\"",
                        csv.getResponseHeaders().getFirst("Content-Disposition")),
                () -> assertTrue(csv.html().startsWith("﻿Reporte de uso del sistema")),
                () -> assertEquals("application/pdf", pdf.getResponseHeaders().getFirst("Content-Type")),
                () -> assertEquals("attachment; filename=\"reporte-uso_2026-11-01_2026-11-30_medico.pdf\"",
                        pdf.getResponseHeaders().getFirst("Content-Disposition")),
                () -> assertTrue(pdf.html().startsWith("%PDF-1.4")));
    }

    @Test
    @DisplayName("Si la descarga falla, vuelve a la página con el error en vez de dar un fichero")
    void descargaConError() throws IOException {
        IntercambioFalso sinPermiso = atender(ReportesUsoHttp.RUTA_DESCARGAR
                + "?idAdministrador=MED-1&periodo=ultimo-mes&formato=csv");
        IntercambioFalso sinFormato = atender(ReportesUsoHttp.RUTA_DESCARGAR + FILTROS + "&formato=doc");
        assertAll(
                () -> assertTrue(sinPermiso.html().contains("Sin permiso")),
                () -> assertTrue(sinPermiso.getResponseHeaders().getFirst("Content-Disposition") == null),
                () -> assertTrue(sinFormato.html().contains("CSV o PDF")));
    }
}

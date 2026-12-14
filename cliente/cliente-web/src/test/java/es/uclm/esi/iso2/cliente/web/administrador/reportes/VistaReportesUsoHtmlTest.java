package es.uclm.esi.iso2.cliente.web.administrador.reportes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administrador.reportes.ReportesUsoHttp.FiltrosFormulario;
import es.uclm.esi.iso2.cliente.web.administrador.reportes.RespuestaReportesUso.TipoError;
import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.Resumen;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorCasoDeUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorTipoUsuario;

@DisplayName("CU38 cliente - HTML de los reportes de uso")
class VistaReportesUsoHtmlTest {

    private static final FiltrosFormulario FILTROS =
            new FiltrosFormulario("ADMIN-1", "personalizado", "2026-11-01", "2026-11-30", "MEDICO");

    private static ReporteUso reporte(List<UsoPorCasoDeUso> porCasoDeUso) {
        return new ReporteUso(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), Rol.MEDICO,
                LocalDateTime.of(2026, 12, 13, 9, 5), new Resumen(3, 5, 1, 0, 7, 2),
                List.of(new UsoPorTipoUsuario("MEDICO", 3, 5, 7, 2),
                        new UsoPorTipoUsuario(ReporteUso.SIN_ROL_CONOCIDO, 0, 0, 0, 0)),
                porCasoDeUso, List.of());
    }

    @Test
    @DisplayName("El formulario marca el periodo y el tipo elegidos; sin periodo, el último mes")
    void opcionesElegidas() {
        String elegido = VistaReportesUsoHtml.formulario(FILTROS);
        String inicial = VistaReportesUsoHtml.formulario(new FiltrosFormulario("ADMIN-1", null, null, null, null));
        assertAll(
                () -> assertTrue(elegido.contains("<option value=\"personalizado\" selected>")),
                () -> assertTrue(elegido.contains("<option value=\"MEDICO\" selected>Médicos</option>")),
                () -> assertTrue(elegido.contains("value=\"2026-11-01\"")),
                () -> assertTrue(inicial.contains("<option value=\"ultimo-mes\" selected>")),
                () -> assertTrue(inicial.contains("<option value=\"\" selected>Todos</option>")));
    }

    @Test
    @DisplayName("El reporte muestra el periodo, las tablas con etiquetas legibles y los dos enlaces de descarga")
    void reporteCompleto() {
        String html = VistaReportesUsoHtml.reporte(FILTROS,
                RespuestaReportesUso.conReporte(reporte(List.of(new UsoPorCasoDeUso("CU11", 7, 2)))));
        assertAll(
                () -> assertTrue(html.contains("Periodo del 01/11/2026 al 30/11/2026 (30 días)")),
                () -> assertTrue(html.contains("Tipo de usuario: Médicos")),
                () -> assertTrue(html.contains("Generado el 13/12/2026 09:05")),
                () -> assertTrue(html.contains("<td>Médicos</td><td>3</td><td>5</td><td>7</td><td>2</td>")),
                () -> assertTrue(html.contains("<td>Sin rol conocido</td>")),
                () -> assertTrue(html.contains("<td>CU11</td><td>7</td><td>2</td>")),
                () -> assertTrue(html.contains("&amp;formato=csv\">CSV")),
                () -> assertTrue(html.contains("&amp;formato=pdf\">PDF")),
                () -> assertTrue(html.contains("No hay actividad en el periodo.")));
    }

    @Test
    @DisplayName("Sin operaciones lo dice en vez de una tabla vacía")
    void sinOperaciones() {
        String html = VistaReportesUsoHtml.reporte(FILTROS, RespuestaReportesUso.conReporte(reporte(List.of())));
        assertTrue(html.contains("No hay operaciones en el periodo."));
    }

    @Test
    @DisplayName("Los errores se muestran escapados y con el formulario relleno")
    void errorEscapado() {
        String html = VistaReportesUsoHtml.reporte(
                new FiltrosFormulario("<b>x</b>", "personalizado", "", "", ""),
                RespuestaReportesUso.error(TipoError.VALIDACION, "<script>mal</script>"));
        assertAll(
                () -> assertTrue(html.contains("Datos no válidos")),
                () -> assertTrue(html.contains("&lt;script&gt;mal&lt;/script&gt;")),
                () -> assertFalse(html.contains("<script>")),
                () -> assertTrue(html.contains("value=\"&lt;b&gt;x&lt;/b&gt;\"")));
    }

    @Test
    @DisplayName("Los enlaces codifican los filtros para la URL")
    void enlaces() {
        assertAll(
                () -> assertEquals("/reportes-uso?idAdministrador=ADMIN+1", VistaReportesUsoHtml.enlaceReportes("ADMIN 1")),
                () -> assertEquals("/reportes-uso/descargar?idAdministrador=ADMIN-1&amp;periodo=personalizado"
                        + "&amp;desde=2026-11-01&amp;hasta=2026-11-30&amp;tipoUsuario=MEDICO&amp;formato=pdf",
                        VistaReportesUsoHtml.enlaceDescarga(FILTROS, "pdf")));
    }
}

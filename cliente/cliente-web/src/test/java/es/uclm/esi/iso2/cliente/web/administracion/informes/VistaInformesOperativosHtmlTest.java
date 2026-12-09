package es.uclm.esi.iso2.cliente.web.administracion.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.informes.InformesOperativosHttp.FiltrosFormulario;
import es.uclm.esi.iso2.cliente.web.administracion.informes.RespuestaInformeOperativo.TipoError;

@DisplayName("CU31 cliente - Vista de los informes operativos")
class VistaInformesOperativosHtmlTest {

    private static final String PELIGROSO = "<script>alert(1)</script>";
    private static final FiltrosFormulario FILTROS = new FiltrosFormulario("ADMVO-1", "2026-12-01", "2026-12-09", "",
            "");

    @Test
    @DisplayName("CE: el formulario es GET, con fechas de tipo date, etiquetas y los valores rellenados")
    void formulario() {
        // Ejecutar
        String html = VistaInformesOperativosHtml.formulario(FILTROS);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/informes-operativos\">")),
                () -> assertTrue(html.contains("<label for=\"desde\">")),
                () -> assertTrue(html.contains("name=\"desde\" type=\"date\" value=\"2026-12-01\"")),
                () -> assertTrue(html.contains("name=\"hasta\" type=\"date\" value=\"2026-12-09\"")),
                () -> assertTrue(html.contains("<label for=\"codigoTipoPrueba\">")),
                () -> assertFalse(html.contains("<h2>")));
    }

    @Test
    @DisplayName("CE: el informe muestra todas sus secciones con los números del servidor y el enlace para exportar")
    void informeCompleto() {
        // Ejecutar
        String html = VistaInformesOperativosHtml.informe(FILTROS,
                RespuestaInformeOperativo.correcta(InformeDePrueba.informe()));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Periodo del 01/12/2026 al 09/12/2026")),
                () -> assertTrue(html.contains("<td>2</td><td>3</td><td>1</td><td>6</td><td>25,0 %</td>")),
                () -> assertTrue(html.contains("<td>MED-1</td><td>1</td><td>2</td><td>1</td><td>4</td><td>7</td>")),
                () -> assertTrue(html.contains("<td>4</td><td>1</td><td>2</td><td>1</td><td>66,7 %</td>")),
                () -> assertTrue(html.contains("En lista de espera: 2 (urgentes 1, preferentes 0, ordinarias 1)")),
                () -> assertTrue(html.contains("días medios desde que se pidieron: 7,3")),
                () -> assertTrue(html.contains("<td>09/12/2026 09:10</td><td>SALA-ECO-1</td><td>TECNICA</td><td>LEVE</td>")),
                () -> assertTrue(html.contains("href=\"/informes-operativos/exportar?idAdministrativo=ADMVO-1&amp;desde=2026-12-01")),
                () -> assertTrue(html.contains("Médico: todos")));
    }

    @Test
    @DisplayName("VL: un informe vacío lo dice en cada sección y muestra los filtros aplicados")
    void informeVacio() {
        // Ejecutar
        String html = VistaInformesOperativosHtml.informe(FILTROS, RespuestaInformeOperativo.correcta(
                InformeDePrueba.vacio()));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("No hay consultas ni pruebas realizadas en el periodo")),
                () -> assertTrue(html.contains("No hay agendas de realización en el periodo")),
                () -> assertTrue(html.contains("No hay incidencias en el periodo")),
                () -> assertTrue(html.contains("<td>0,0 %</td>")),
                () -> assertTrue(html.contains("Médico: MED-9 · Tipo de prueba: TAC-ABD")));
    }

    @Test
    @DisplayName("ERR: los errores se muestran con su título y el formulario para corregirlos")
    void errores() {
        // Ejecutar
        String permisos = VistaInformesOperativosHtml.informe(FILTROS,
                RespuestaInformeOperativo.error(TipoError.PERMISOS, "Solo administrativos"));
        String validacion = VistaInformesOperativosHtml.informe(FILTROS,
                RespuestaInformeOperativo.error(TipoError.VALIDACION, "Periodo"));
        String conflicto = VistaInformesOperativosHtml.informe(FILTROS,
                RespuestaInformeOperativo.error(TipoError.CONFLICTO, "x"));
        // Comprobar
        assertAll(
                () -> assertTrue(permisos.contains("<p class=\"error\" role=\"alert\"><strong>Sin permisos:")),
                () -> assertTrue(permisos.contains("Generar informe")),
                () -> assertFalse(permisos.contains("Exportar a CSV")),
                () -> assertTrue(validacion.contains("Revise los datos")),
                () -> assertTrue(conflicto.contains("No se puede realizar la operación")));
    }

    @Test
    @DisplayName("ERR: escapa los datos del servidor y del formulario")
    void escapa() {
        // Ejecutar
        String html = VistaInformesOperativosHtml.informe(new FiltrosFormulario(PELIGROSO, PELIGROSO, PELIGROSO,
                PELIGROSO, PELIGROSO), RespuestaInformeOperativo.correcta(InformeDePrueba.informe(PELIGROSO, PELIGROSO)));
        String error = VistaInformesOperativosHtml.informe(FILTROS, RespuestaInformeOperativo.error(TipoError.PERMISOS,
                PELIGROSO));
        // Comprobar
        assertAll(
                () -> assertFalse(html.contains(PELIGROSO)),
                () -> assertFalse(error.contains(PELIGROSO)),
                () -> assertTrue(html.contains("&lt;script&gt;")));
    }

    @Test
    @DisplayName("CE: el enlace del menú lleva el administrativo")
    void enlaceMenu() {
        // Ejecutar y comprobar
        assertTrue(VistaInformesOperativosHtml.enlaceInformes("ADMVO-1").equals(
                "/informes-operativos?idAdministrativo=ADMVO-1"));
    }
}

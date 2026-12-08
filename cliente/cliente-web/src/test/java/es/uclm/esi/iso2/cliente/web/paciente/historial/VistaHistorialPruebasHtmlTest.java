package es.uclm.esi.iso2.cliente.web.paciente.historial;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.paciente.historial.RespuestaHistorialPruebas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoDetallePrueba;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoHistorialPruebas;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoPruebaRealizada;

@DisplayName("CU07 cliente - Vista del historial de pruebas")
class VistaHistorialPruebasHtmlTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 20, 10, 15);
    private static final String PELIGROSO = "<script>alert(1)</script>";

    private static RespuestaHistorialPruebas historial(ResultadoPruebaRealizada... pruebas) {
        return RespuestaHistorialPruebas.conHistorial(new ResultadoHistorialPruebas("PAC-3", List.of(pruebas)));
    }

    @Test
    @DisplayName("CE: el acceso tiene el formulario GET con el paciente rellenado y su etiqueta")
    void acceso() {
        // Ejecutar
        String html = VistaHistorialPruebasHtml.acceso("PAC-3");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/historial-pruebas\">")),
                () -> assertTrue(html.contains("<label for=\"idPaciente\">")),
                () -> assertTrue(html.contains("value=\"PAC-3\"")),
                () -> assertTrue(html.contains("lang=\"es\"")));
    }

    @Test
    @DisplayName("CE: el historial lista cada prueba en orden, con su resultado y el enlace a su detalle")
    void historialConPruebas() {
        // Ejecutar
        String html = VistaHistorialPruebasHtml.historial("PAC-3", historial(
                new ResultadoPruebaRealizada("CITA-2", "TAC abdominal con contraste", "TAC", FECHA, false),
                new ResultadoPruebaRealizada("CITA-1", "Radiografía de tórax", "RADIOGRAFIA", FECHA.minusDays(30), true)));
        // Comprobar
        assertAll(
                () -> assertTrue(html.indexOf("TAC abdominal") < html.indexOf("Radiografía de tórax")),
                () -> assertTrue(html.contains("<td>20/11/2026 10:15</td>")),
                () -> assertTrue(html.contains("Pendiente de informe")),
                () -> assertTrue(html.contains("Informe disponible")),
                () -> assertTrue(html.contains("<td>Radiografía</td>")),
                () -> assertTrue(html.contains("href=\"/historial-pruebas/prueba?idPaciente=PAC-3&amp;idCita=CITA-1\"")));
    }

    @Test
    @DisplayName("VL: un historial vacío lo dice y no pinta la tabla")
    void historialVacio() {
        // Ejecutar
        String html = VistaHistorialPruebasHtml.historial("PAC-3", historial());
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Todavía no tiene pruebas realizadas")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("CE: el detalle con informe muestra sus tres apartados, la firma y si es una versión corregida")
    void detalleInformado() {
        // Ejecutar
        String html = VistaHistorialPruebasHtml.detalle("PAC-3", RespuestaHistorialPruebas.conDetalle(
                new ResultadoDetallePrueba("CITA-1", "PAC-3", "Radiografía de tórax", "RADIOGRAFIA", FECHA, "INF-2", 2,
                        FECHA.plusDays(2), "Hallazgos", "Conclusión", "Recomendaciones")));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<dd>Hallazgos</dd>")),
                () -> assertTrue(html.contains("<dd>Conclusión</dd>")),
                () -> assertTrue(html.contains("<dd>Recomendaciones</dd>")),
                () -> assertTrue(html.contains("Informe firmado el 22/11/2026 10:15 (versión 2, corregida)")),
                () -> assertTrue(html.contains("href=\"/historial-pruebas?idPaciente=PAC-3\"")));
    }

    @Test
    @DisplayName("CE: el detalle sin informe dice que está pendiente; la versión 1 no se marca como corregida")
    void detalleSinInforme() {
        // Ejecutar
        String pendiente = VistaHistorialPruebasHtml.detalle("PAC-3", RespuestaHistorialPruebas.conDetalle(
                new ResultadoDetallePrueba("CITA-3", "PAC-3", "Prueba diagnóstica", null, FECHA, null, null, null,
                        null, null, null)));
        String primera = VistaHistorialPruebasHtml.detalle("PAC-3", RespuestaHistorialPruebas.conDetalle(
                new ResultadoDetallePrueba("CITA-1", "PAC-3", "Mamografía", "MAMOGRAFIA", FECHA, "INF-1", 1, FECHA,
                        "H", "C", "R")));
        // Comprobar
        assertAll(
                () -> assertTrue(pendiente.contains("Pendiente de informe")),
                () -> assertTrue(pendiente.contains("<dd>No indicada</dd>")),
                () -> assertFalse(pendiente.contains("Hallazgos")),
                () -> assertFalse(primera.contains("corregida")));
    }

    @Test
    @DisplayName("ERR: los errores salen con su título y un enlace para volver")
    void errores() {
        // Ejecutar
        String historial = VistaHistorialPruebasHtml.historial("MED-1",
                RespuestaHistorialPruebas.error(TipoError.PERMISOS, "Solo pacientes"));
        String validacion = VistaHistorialPruebasHtml.detalle("PAC-3",
                RespuestaHistorialPruebas.error(TipoError.VALIDACION, "Falta la prueba"));
        String conflicto = VistaHistorialPruebasHtml.detalle("PAC-3",
                RespuestaHistorialPruebas.error(TipoError.CONFLICTO, "No realizada"));
        // Comprobar
        assertAll(
                () -> assertTrue(historial.contains("<p class=\"error\" role=\"alert\"><strong>Sin permisos:")),
                () -> assertTrue(historial.contains("value=\"MED-1\"")),
                () -> assertTrue(validacion.contains("Revise los datos")),
                () -> assertTrue(conflicto.contains("No se puede realizar la operación")),
                () -> assertTrue(conflicto.contains("Volver a mi historial")));
    }

    @Test
    @DisplayName("ERR: escapa el texto que viene del servidor y del usuario")
    void escapa() {
        // Ejecutar
        String lista = VistaHistorialPruebasHtml.historial(PELIGROSO, RespuestaHistorialPruebas.conHistorial(
                new ResultadoHistorialPruebas(PELIGROSO, List.of(
                        new ResultadoPruebaRealizada(PELIGROSO, PELIGROSO, PELIGROSO, FECHA, false)))));
        String detalle = VistaHistorialPruebasHtml.detalle(PELIGROSO, RespuestaHistorialPruebas.conDetalle(
                new ResultadoDetallePrueba(PELIGROSO, "PAC-3", PELIGROSO, PELIGROSO, FECHA, "INF-1", 1, FECHA,
                        PELIGROSO, PELIGROSO, PELIGROSO)));
        String error = VistaHistorialPruebasHtml.detalle("PAC-3",
                RespuestaHistorialPruebas.error(TipoError.PERMISOS, PELIGROSO));
        // Comprobar
        assertAll(
                () -> assertFalse(lista.contains(PELIGROSO)),
                () -> assertFalse(detalle.contains(PELIGROSO)),
                () -> assertFalse(error.contains(PELIGROSO)),
                () -> assertTrue(detalle.contains("&lt;script&gt;")));
    }

    @Test
    @DisplayName("CE: nombres legibles de las modalidades conocidas; una nueva se muestra tal cual")
    void modalidades() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("Ecografía", VistaHistorialPruebasHtml.nombreModalidad("ECOGRAFIA")),
                () -> assertEquals("Mamografía", VistaHistorialPruebasHtml.nombreModalidad("MAMOGRAFIA")),
                () -> assertEquals("TAC", VistaHistorialPruebasHtml.nombreModalidad("TAC")),
                () -> assertEquals("Resonancia magnética", VistaHistorialPruebasHtml.nombreModalidad("RESONANCIA")),
                () -> assertEquals("PET", VistaHistorialPruebasHtml.nombreModalidad("PET")));
    }
}

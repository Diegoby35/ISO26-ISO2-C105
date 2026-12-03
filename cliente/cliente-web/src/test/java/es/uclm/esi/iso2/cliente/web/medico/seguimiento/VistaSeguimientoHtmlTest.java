package es.uclm.esi.iso2.cliente.web.medico.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.seguimiento.RespuestaSeguimiento.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.seguimiento.ResultadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

/** Tests de la vista HTML del CU12, llamando directamente a sus métodos con resultados construidos aquí. */
@DisplayName("CU12 cliente - Vista de prescripciones de seguimiento")
class VistaSeguimientoHtmlTest {

    private static final String PELIGROSO = "<script>alert(1)</script>";
    private static final List<TipoPrueba> TIPOS = List.of(
            new TipoPrueba("RX-TORAX", "Radiografía de tórax", Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno()),
            new TipoPrueba("MAMO", "Mamografía", Modalidad.MAMOGRAFIA, RequisitosPrueba.ninguno()));

    private static ResultadoPrescripcion resultado(String observaciones, Periodicidad periodicidad,
                                                   List<LocalDate> proximas) {
        return new ResultadoPrescripcion("PSG-1", "PAC-1", "MED-1", "RX-TORAX", "Radiografía de tórax",
                MotivoSeguimiento.CONTROL_NODULOS, observaciones, periodicidad, LocalDate.of(2026, 12, 1),
                LocalDateTime.of(2026, 11, 27, 10, 0), EstadoPrescripcion.ACTIVA, proximas);
    }

    @Test
    @DisplayName("La página tiene el formulario de consulta (GET) y el de prescripción (POST)")
    void paginaVacia() {
        // Ejecutar
        String html = VistaSeguimientoHtml.pagina(TIPOS, null, null, null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("lang=\"es\"")),
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/seguimiento\">")),
                () -> assertTrue(html.contains("<form method=\"post\" action=\"/seguimiento\">")),
                () -> assertTrue(html.contains("<option value=\"MAMO\">Mamografía (MAMOGRAFIA)</option>")),
                () -> assertTrue(html.contains("<option value=\"REVISION_ONCOLOGICA\">Revisión oncológica</option>")),
                () -> assertTrue(html.contains("value=\"SEMANAS\"> Semanas")),
                () -> assertTrue(html.contains("type=\"date\"")),
                () -> assertFalse(html.contains("<table>")),
                () -> assertFalse(html.contains("role=\"alert\"")));
    }

    @Test
    @DisplayName("Tras un error conserva lo escrito y muestra el error de cada tipo con su título")
    void conservaDatosYError() {
        // Preparar
        FormularioPrescripcion anterior = new FormularioPrescripcion("PAC-2", "MAMO", "OTRO", "Texto", "3", "MESES",
                "2", "2026-12-01");
        // Ejecutar
        String html = VistaSeguimientoHtml.pagina(TIPOS, "MED-1", anterior,
                RespuestaSeguimiento.error(TipoError.PERMISOS, "No está a su cargo"), null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<p class=\"error\" role=\"alert\"><strong>Sin permisos:</strong> No está a su cargo")),
                () -> assertTrue(html.contains("value=\"MED-1\"")),
                () -> assertTrue(html.contains("value=\"PAC-2\"")),
                () -> assertTrue(html.contains("value=\"MAMO\" selected")),
                () -> assertTrue(html.contains("value=\"OTRO\" selected")),
                () -> assertTrue(html.contains(">Texto</textarea>")),
                () -> assertTrue(html.contains("value=\"MESES\" checked")),
                () -> assertTrue(html.contains("value=\"2026-12-01\"")),
                () -> assertEquals("Revise los datos",
                        VistaSeguimientoHtml.titulo(RespuestaSeguimiento.error(TipoError.VALIDACION, "x"))),
                () -> assertEquals("No se puede realizar la operación",
                        VistaSeguimientoHtml.titulo(RespuestaSeguimiento.error(TipoError.CONFLICTO, "x"))));
    }

    @Test
    @DisplayName("El listado muestra cada prescripción con su periodicidad y próximas revisiones")
    void listado() {
        // Preparar
        RespuestaSeguimiento listado = RespuestaSeguimiento.listado(List.of(resultado("",
                new Periodicidad(6, UnidadPeriodicidad.MESES, 4), List.of(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 6, 1)))));
        // Ejecutar
        String html = VistaSeguimientoHtml.pagina(TIPOS, "MED-1", FormularioPrescripcion.paraPaciente("PAC-1"), null, listado);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<table>")),
                () -> assertTrue(html.contains("<td>PSG-1</td>")),
                () -> assertTrue(html.contains("<td>Control de nódulos</td>")),
                () -> assertTrue(html.contains("<td>Cada 6 meses, 4 revisiones</td>")),
                () -> assertTrue(html.contains("<td>01/12/2026, 01/06/2027</td>")),
                () -> assertTrue(html.contains("<td>ACTIVA</td><td>MED-1</td>")));
    }

    @Test
    @DisplayName("Un listado vacío y uno con error se presentan con un texto, sin tabla")
    void listadoVacioYError() {
        // Ejecutar
        String vacio = VistaSeguimientoHtml.pagina(TIPOS, "MED-1", null, null, RespuestaSeguimiento.listado(List.of()));
        String error = VistaSeguimientoHtml.pagina(TIPOS, "MED-1", null, null,
                RespuestaSeguimiento.error(TipoError.PERMISOS, "No es suyo"));
        // Comprobar
        assertAll(
                () -> assertTrue(vacio.contains("El paciente no tiene prescripciones de seguimiento.")),
                () -> assertFalse(vacio.contains("<table>")),
                () -> assertTrue(error.contains("Sin permisos:</strong> No es suyo")));
    }

    @Test
    @DisplayName("La confirmación muestra la prescripción y enlaza con las del paciente")
    void confirmacion() {
        // Ejecutar
        String html = VistaSeguimientoHtml.confirmacion(resultado("Nódulo",
                new Periodicidad(1, UnidadPeriodicidad.SEMANAS, 1), List.of()), "MED-1");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Prescripción de seguimiento registrada")),
                () -> assertTrue(html.contains("<strong>PSG-1</strong>")),
                () -> assertTrue(html.contains("Cada 1 semana, 1 revisión")),
                () -> assertTrue(html.contains("Observaciones: Nódulo")),
                () -> assertTrue(html.contains("Próximas revisiones previstas: Ninguna")),
                () -> assertTrue(html.contains("href=\"/seguimiento?idMedico=MED-1&amp;idPaciente=PAC-1\"")));
    }

    @Test
    @DisplayName("Sin observaciones no se muestra esa línea, y la periodicidad indefinida se indica")
    void sinObservacionesIndefinida() {
        // Ejecutar
        String html = VistaSeguimientoHtml.confirmacion(resultado("",
                new Periodicidad(2, UnidadPeriodicidad.SEMANAS, null), List.of()), "MED-1");
        // Comprobar
        assertAll(
                () -> assertFalse(html.contains("Observaciones:")),
                () -> assertTrue(html.contains("Cada 2 semanas, sin fin fijado")),
                () -> assertEquals("Cada 1 mes, sin fin fijado",
                        VistaSeguimientoHtml.periodicidad(new Periodicidad(1, UnidadPeriodicidad.MESES, null))));
    }

    @Test
    @DisplayName("ERR: todo texto externo se escapa (formulario, listado, confirmación y enlace)")
    void escapa() {
        // Preparar
        FormularioPrescripcion anterior = new FormularioPrescripcion(PELIGROSO, null, null, PELIGROSO, PELIGROSO,
                null, null, null);
        ResultadoPrescripcion peligroso = new ResultadoPrescripcion(PELIGROSO, PELIGROSO, PELIGROSO, "X", PELIGROSO,
                MotivoSeguimiento.OTRO, PELIGROSO, new Periodicidad(1, UnidadPeriodicidad.MESES, null),
                LocalDate.of(2026, 12, 1), LocalDateTime.of(2026, 11, 27, 10, 0), EstadoPrescripcion.ACTIVA, List.of());
        // Ejecutar
        String pagina = VistaSeguimientoHtml.pagina(TIPOS, PELIGROSO, anterior,
                RespuestaSeguimiento.error(TipoError.VALIDACION, PELIGROSO), RespuestaSeguimiento.listado(List.of(peligroso)));
        String confirmacion = VistaSeguimientoHtml.confirmacion(peligroso, PELIGROSO);
        // Comprobar
        assertAll(
                () -> assertFalse(pagina.contains(PELIGROSO)),
                () -> assertFalse(confirmacion.contains(PELIGROSO)),
                () -> assertTrue(pagina.contains("&lt;script&gt;")),
                () -> assertFalse(VistaSeguimientoHtml.enlaceSeguimiento("a&b", "<x>").contains("<x>")));
    }
}

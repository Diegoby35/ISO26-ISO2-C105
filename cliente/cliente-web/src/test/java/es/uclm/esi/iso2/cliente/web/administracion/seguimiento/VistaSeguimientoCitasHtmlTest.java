package es.uclm.esi.iso2.cliente.web.administracion.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.seguimiento.RespuestaSeguimientoCitas.TipoError;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoGeneracionSeguimiento;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoNecesidadCita;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoNecesidadesCita;
import es.uclm.esi.iso2.servidor.necesidadcita.EstadoNecesidadCita;

@DisplayName("CU13 cliente - Vista de citas de seguimiento")
class VistaSeguimientoCitasHtmlTest {

    private static ResultadoNecesidadCita necesidad(String id, String paciente) {
        return new ResultadoNecesidadCita(id, "P1", paciente, "RX-TORAX", 2, LocalDate.of(2026, 11, 30),
                LocalDateTime.of(2026, 11, 30, 10, 0), EstadoNecesidadCita.PENDIENTE);
    }

    private static RespuestaSeguimientoCitas pendientes(ResultadoNecesidadCita... necesidades) {
        return RespuestaSeguimientoCitas.conPendientes(new ResultadoNecesidadesCita(List.of(necesidades)));
    }

    @Test
    @DisplayName("El acceso pide el administrativo y envía por GET a la ruta del caso de uso")
    void acceso() {
        String html = VistaSeguimientoCitasHtml.acceso();

        assertAll(
                () -> assertTrue(html.contains("action=\"/citas-seguimiento\"")),
                () -> assertTrue(html.contains("name=\"idAdministrativo\"")));
    }

    @Test
    @DisplayName("El listado muestra cada necesidad y el botón de generar con su POST")
    void listado() {
        String html = VistaSeguimientoCitasHtml.listado("ADMVO-1", pendientes(necesidad("P1-R2", "PAC-1")), null);

        assertAll(
                () -> assertTrue(html.contains("P1-R2")),
                () -> assertTrue(html.contains("PAC-1")),
                () -> assertTrue(html.contains("RX-TORAX")),
                () -> assertTrue(html.contains("2026-11-30")),
                () -> assertTrue(html.contains("action=\"/citas-seguimiento/generar\"")),
                () -> assertTrue(html.contains("method=\"post\"")));
    }

    @Test
    @DisplayName("Sin necesidades muestra un mensaje en lugar de la tabla")
    void vacio() {
        String html = VistaSeguimientoCitasHtml.listado("ADMVO-1", pendientes(), null);

        assertAll(
                () -> assertTrue(html.contains("No hay citas de seguimiento pendientes")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("Tras generar a mano muestra el resumen de la ejecución")
    void resumen() {
        RespuestaSeguimientoCitas generacion = RespuestaSeguimientoCitas.conGeneracion(
                new ResultadoGeneracionSeguimiento(4, 1, List.of(necesidad("P1-R1", "PAC-1"))));

        String html = VistaSeguimientoCitasHtml.listado("ADMVO-1", pendientes(), generacion);

        assertTrue(html.contains("1 necesidades nuevas, 4 prescripciones evaluadas, 1 omitidas"));
    }

    @Test
    @DisplayName("Un error al consultar muestra su título y el enlace para volver")
    void errorAlConsultar() {
        String html = VistaSeguimientoCitasHtml.listado("MED-1",
                RespuestaSeguimientoCitas.error(TipoError.PERMISOS, "Sin credencial"), null);

        assertAll(
                () -> assertTrue(html.contains("Sin permisos")),
                () -> assertTrue(html.contains("role=\"alert\"")),
                () -> assertTrue(html.contains("Volver al acceso")));
    }

    @Test
    @DisplayName("Un error al generar sale como alerta junto al listado, con los otros dos títulos")
    void errorAlGenerar() {
        String validacion = VistaSeguimientoCitasHtml.listado("A", pendientes(),
                RespuestaSeguimientoCitas.error(TipoError.VALIDACION, "m"));
        String conflicto = VistaSeguimientoCitasHtml.listado("A", pendientes(),
                RespuestaSeguimientoCitas.error(TipoError.CONFLICTO, "m"));

        assertAll(
                () -> assertTrue(validacion.contains("Revise los datos")),
                () -> assertTrue(conflicto.contains("No se puede realizar la operación")));
    }

    @Test
    @DisplayName("Todo texto externo se escapa")
    void escapa() {
        String peligro = "<script>alert(1)</script>";

        String html = VistaSeguimientoCitasHtml.listado("ADMVO-1", pendientes(necesidad("P1-R1", peligro)), null);

        assertAll(
                () -> assertFalse(html.contains(peligro)),
                () -> assertTrue(html.contains("&lt;script&gt;")),
                () -> assertTrue(VistaSeguimientoCitasHtml.enlaceSeguimientoCitas("a b").contains("a+b")
                        || VistaSeguimientoCitasHtml.enlaceSeguimientoCitas("a b").contains("a%20b")));
    }
}

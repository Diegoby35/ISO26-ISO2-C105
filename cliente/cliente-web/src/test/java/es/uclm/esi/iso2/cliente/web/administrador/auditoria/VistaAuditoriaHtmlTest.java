package es.uclm.esi.iso2.cliente.web.administrador.auditoria;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administrador.auditoria.RespuestaAuditoria.TipoError;
import es.uclm.esi.iso2.servidor.administrador.auditoria.ResultadoAuditoria;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;

/** Tests de la vista HTML del CU35. */
@DisplayName("CU35 cliente - Vista HTML de la auditoría")
class VistaAuditoriaHtmlTest {

    private static final AccesoClinico PERMITIDO = new AccesoClinico("A-1", LocalDateTime.of(2026, 11, 20, 9, 15),
            "CU11", "MED-1", "PAC-1", TipoRecursoClinico.SOLICITUD_PRUEBA, "SOL-1", OperacionClinica.CREAR,
            ResultadoAcceso.PERMITIDO);
    private static final AccesoClinico DENEGADO = new AccesoClinico("A-2", LocalDateTime.of(2026, 11, 21, 16, 40),
            "CU14", "<script>alert(1)</script>", "PAC-1", TipoRecursoClinico.SOLICITUD_PRUEBA, null,
            OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);

    @Nested
    @DisplayName("Formulario de búsqueda")
    class Formulario {

        @Test
        @DisplayName("Sin consulta muestra el formulario GET con lo escrito y sin tabla")
        void formularioSinConsulta() {
            // Ejecutar
            String html = VistaAuditoriaHtml.busqueda("ADMIN-1", "\"PAC\"", "2026-11-01", null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<form method=\"get\" action=\"/auditoria\">")),
                    () -> assertTrue(html.contains("value=\"ADMIN-1\"")),
                    () -> assertTrue(html.contains("value=\"&quot;PAC&quot;\"")),
                    () -> assertTrue(html.contains("type=\"date\" value=\"2026-11-01\"")),
                    () -> assertFalse(html.contains("<table>")));
        }

        @Test
        @DisplayName("El enlace a la auditoría de un paciente codifica los parámetros")
        void enlace() {
            // Ejecutar
            String enlace = VistaAuditoriaHtml.enlaceAuditoria("ADMIN 1", "PAC-1");
            // Comprobar
            assertEquals("/auditoria?idAdministrador=ADMIN+1&amp;idPaciente=PAC-1", enlace);
        }
    }

    @Nested
    @DisplayName("Resultado de la consulta")
    class Resultado {

        @Test
        @DisplayName("Muestra cada acceso con sus datos, el recuento y los denegados destacados, sin botones")
        void tablaDeAccesos() {
            // Preparar
            RespuestaAuditoria respuesta = RespuestaAuditoria.correcta(
                    new ResultadoAuditoria("PAC-1", null, null, List.of(DENEGADO, PERMITIDO)));
            // Ejecutar
            String html = VistaAuditoriaHtml.busqueda("ADMIN-1", "PAC-1", null, null, respuesta);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Accesos a los datos de PAC-1")),
                    () -> assertTrue(html.contains("2 accesos, de ellos 1 denegados.")),
                    () -> assertTrue(html.contains("<tr><td>2026-11-20 09:15</td><td>MED-1</td><td>CU11</td>"
                            + "<td>CREAR</td><td>SOLICITUD_PRUEBA</td><td>SOL-1</td><td>PERMITIDO</td></tr>")),
                    () -> assertTrue(html.contains("<strong class=\"error\">DENEGADO</strong>")),
                    () -> assertTrue(html.contains("<td>-</td>")),
                    () -> assertFalse(html.contains("<button type=\"submit\">Borrar")),
                    () -> assertEquals(1, html.split("<form").length - 1));
        }

        @Test
        @DisplayName("ERR: escapa el texto peligroso que venga en una traza")
        void escapaTexto() {
            // Preparar
            RespuestaAuditoria respuesta = RespuestaAuditoria.correcta(
                    new ResultadoAuditoria("PAC-1", null, null, List.of(DENEGADO)));
            // Ejecutar
            String html = VistaAuditoriaHtml.busqueda("ADMIN-1", "PAC-1", null, null, respuesta);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")),
                    () -> assertFalse(html.contains("<script>")));
        }

        @Test
        @DisplayName("Sin accesos avisa de que no hay ninguno")
        void sinAccesos() {
            // Ejecutar
            String html = VistaAuditoriaHtml.busqueda("ADMIN-1", "PAC-9", null, null,
                    RespuestaAuditoria.correcta(new ResultadoAuditoria("PAC-9", null, null, List.of())));
            // Comprobar
            assertTrue(html.contains("No hay accesos registrados con esos criterios."));
        }

        @Test
        @DisplayName("Cada tipo de error se muestra con su título y el formulario se mantiene")
        void errores() {
            // Ejecutar
            String permisos = VistaAuditoriaHtml.busqueda("MED-1", "PAC-1", null, null,
                    RespuestaAuditoria.error(TipoError.PERMISOS, "Solo el administrador"));
            String validacion = VistaAuditoriaHtml.busqueda("ADMIN-1", "PAC-1", null, null,
                    RespuestaAuditoria.error(TipoError.VALIDACION, "Fechas"));
            String conflicto = VistaAuditoriaHtml.busqueda("ADMIN-1", "PAC-1", null, null,
                    RespuestaAuditoria.error(TipoError.CONFLICTO, "Otro"));
            // Comprobar
            assertAll(
                    () -> assertTrue(permisos.contains("<strong>Sin permisos:</strong> Solo el administrador")),
                    () -> assertTrue(permisos.contains("<form")),
                    () -> assertTrue(validacion.contains("Revise los datos")),
                    () -> assertTrue(conflicto.contains("No se puede realizar la operación")));
        }
    }
}

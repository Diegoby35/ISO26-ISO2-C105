package es.uclm.esi.iso2.cliente.web.administrador.actividad;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administrador.actividad.RespuestaActividad.TipoError;
import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.actividad.ResultadoActividad;

/** Tests de la vista HTML del CU34. */
@DisplayName("CU34 cliente - Vista HTML de la auditoría del sistema")
class VistaActividadHtmlTest {

    private static final EventoSistema CORRECTO = new EventoSistema("E-1", LocalDateTime.of(2026, 12, 1, 9, 30),
            "ADMIN-1", TipoEventoSistema.CAMBIO_CONFIGURACION, "CU32", "Horario modificado", ResultadoEvento.CORRECTO);
    private static final EventoSistema DENEGADO = new EventoSistema("E-2", LocalDateTime.of(2026, 12, 2, 23, 50),
            "<script>alert(1)</script>", TipoEventoSistema.INICIO_SESION, "SSO", null, ResultadoEvento.DENEGADO);
    private static final EventoSistema FALLIDO = new EventoSistema("E-3", LocalDateTime.of(2026, 12, 3, 10, 0),
            "ADMIN-1", TipoEventoSistema.CONSULTA_AUDITORIA, "CU34", "Fechas", ResultadoEvento.FALLIDO);

    private static RespuestaActividad correcta(EventoSistema... eventos) {
        return RespuestaActividad.correcta(new ResultadoActividad(null, null, null, null, List.of(eventos)));
    }

    @Nested
    @DisplayName("Formulario de filtros")
    class Formulario {

        @Test
        @DisplayName("Sin consulta muestra el formulario GET con lo escrito, el tipo elegido y sin tabla")
        void formularioSinConsulta() {
            // Ejecutar
            String html = VistaActividadHtml.busqueda("ADMIN-1", "\"MED\"", "2026-11-01", null, "CAMBIO_ROL", null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<form method=\"get\" action=\"/actividad\">")),
                    () -> assertTrue(html.contains("value=\"ADMIN-1\"")),
                    () -> assertTrue(html.contains("value=\"&quot;MED&quot;\"")),
                    () -> assertTrue(html.contains("type=\"date\" value=\"2026-11-01\"")),
                    () -> assertTrue(html.contains("<label for=\"tipo\">")),
                    () -> assertTrue(html.contains("<option value=\"CAMBIO_ROL\" selected>Cambio de rol</option>")),
                    () -> assertTrue(html.contains("<option value=\"\">Todos</option>")),
                    () -> assertFalse(html.contains("<table>")));
        }

        @Test
        @DisplayName("Sin tipo elegido marca 'Todos' y ofrece todos los tipos de evento")
        void todosLosTipos() {
            // Ejecutar
            String html = VistaActividadHtml.busqueda(null, null, null, null, null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<option value=\"\" selected>Todos</option>")),
                    () -> assertEquals(TipoEventoSistema.values().length + 1, html.split("<option").length - 1));
        }

        @Test
        @DisplayName("El enlace a la auditoría del sistema codifica el administrador")
        void enlace() {
            // Ejecutar y comprobar
            assertEquals("/actividad?idAdministrador=ADMIN+1", VistaActividadHtml.enlaceActividad("ADMIN 1"));
        }
    }

    @Nested
    @DisplayName("Resultado de la consulta")
    class Resultado {

        @Test
        @DisplayName("Muestra cada evento con sus datos, el recuento y las anomalías destacadas, sin botones")
        void tablaDeEventos() {
            // Ejecutar
            String html = VistaActividadHtml.busqueda("ADMIN-1", null, null, null, null,
                    correcta(FALLIDO, DENEGADO, CORRECTO));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("3 eventos, de ellos 1 denegados y 1 fallidos.")),
                    () -> assertTrue(html.contains("<tr><td>2026-12-01 09:30</td><td>ADMIN-1</td><td>ADMINISTRACION</td>"
                            + "<td>Cambio de configuración</td><td>CU32</td><td>Horario modificado</td>"
                            + "<td>CORRECTO</td></tr>")),
                    () -> assertTrue(html.contains("<td>SESION</td><td>Inicio de sesión</td><td>SSO</td><td>-</td>")),
                    () -> assertTrue(html.contains("<strong class=\"error\">DENEGADO</strong>")),
                    () -> assertTrue(html.contains("<strong class=\"error\">FALLIDO</strong>")),
                    () -> assertFalse(html.contains("Borrar")),
                    () -> assertEquals(1, html.split("<form").length - 1));
        }

        @Test
        @DisplayName("ERR: escapa el texto peligroso que venga en un evento")
        void escapaTexto() {
            // Ejecutar
            String html = VistaActividadHtml.busqueda("ADMIN-1", null, null, null, null, correcta(DENEGADO));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")),
                    () -> assertFalse(html.contains("<script>")));
        }

        @Test
        @DisplayName("Sin eventos avisa de que no hay ninguno")
        void sinEventos() {
            // Ejecutar
            String html = VistaActividadHtml.busqueda("ADMIN-1", "PAC-9", null, null, null, correcta());
            // Comprobar
            assertTrue(html.contains("No hay eventos registrados con esos criterios."));
        }

        @Test
        @DisplayName("Cada tipo de error se muestra con su título y el formulario se mantiene")
        void errores() {
            // Ejecutar
            String permisos = VistaActividadHtml.busqueda("MED-1", null, null, null, null,
                    RespuestaActividad.error(TipoError.PERMISOS, "Solo el administrador"));
            String validacion = VistaActividadHtml.busqueda("ADMIN-1", null, null, null, null,
                    RespuestaActividad.error(TipoError.VALIDACION, "Fechas"));
            String conflicto = VistaActividadHtml.busqueda("ADMIN-1", null, null, null, null,
                    RespuestaActividad.error(TipoError.CONFLICTO, "Otro"));
            // Comprobar
            assertAll(
                    () -> assertTrue(permisos.contains("<strong>Sin permisos:</strong> Solo el administrador")),
                    () -> assertTrue(permisos.contains("<form")),
                    () -> assertTrue(validacion.contains("Revise los datos")),
                    () -> assertTrue(conflicto.contains("No se puede realizar la operación")));
        }
    }
}

package es.uclm.esi.iso2.cliente.web.administrador.estadisticas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administrador.estadisticas.RespuestaEstadisticasGlobales.TipoError;
import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.TendenciaMensual;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.UsoTipoPrueba;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.UsuariosPorRol;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;

@DisplayName("CU37 cliente - Vista HTML de estadísticas globales")
class VistaEstadisticasGlobalesHtmlTest {

    private static ResultadoEstadisticasGlobales ejemplo() {
        return new ResultadoEstadisticasGlobales(LocalDate.of(2026, 12, 13), LocalDate.of(2026, 1, 1),
                List.of(new UsuariosPorRol(Rol.ADMINISTRADOR, 1, 100)),
                List.of(new ResultadoEstadisticasGlobales.SolicitudesPorEstado(EstadoSolicitud.PENDIENTE, 2)),
                List.of(new ResultadoEstadisticasGlobales.CitasPorEstado(EstadoCita.PROGRAMADA, 1)),
                List.of(new TendenciaMensual(LocalDate.of(2026, 12, 1), 2, 1, 100, 50)),
                List.of(new UsoTipoPrueba("XSS", "<script>alert(1)</script>", null, 2, 100)));
    }

    @Nested
    @DisplayName("Formulario")
    class Formulario {

        @Test
        @DisplayName("muestra un formulario GET y permite volver a consultar desde un error")
        void formularioYError() {
            // Ejecutar
            String html = VistaEstadisticasGlobalesHtml.pagina("ADMIN-1",
                    RespuestaEstadisticasGlobales.error(TipoError.PERMISOS, "No es administrador"));

            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<form method=\"get\" action=\"/estadisticas-globales\">")),
                    () -> assertTrue(html.contains("value=\"ADMIN-1\"")),
                    () -> assertTrue(html.contains("role=\"alert\"")),
                    () -> assertTrue(html.contains("Volver a consultar")),
                    () -> assertFalse(html.contains("<table>")));
        }

        @Test
        @DisplayName("el enlace codifica el identificador del administrador")
        void enlace() {
            assertEquals("/estadisticas-globales?idAdministrador=ADMIN+1",
                    VistaEstadisticasGlobalesHtml.enlaceEstadisticas("ADMIN 1"));
        }
    }

    @Nested
    @DisplayName("Panel agregado")
    class Panel {

        @Test
        @DisplayName("representa indicadores con barras accesibles y escapa datos externos")
        void muestraGraficasYEscapa() {
            // Ejecutar
            String html = VistaEstadisticasGlobalesHtml.pagina("ADMIN-1",
                    RespuestaEstadisticasGlobales.correcta(ejemplo()));

            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Usuarios por rol")),
                    () -> assertTrue(html.contains("Solicitudes por estado")),
                    () -> assertTrue(html.contains("Citas por estado")),
                    () -> assertTrue(html.contains("Tendencia mensual")),
                    () -> assertTrue(html.contains("<progress max=\"100\" value=\"100\">")),
                    () -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")),
                    () -> assertFalse(html.contains("<script>alert(1)</script>")),
                    () -> assertTrue(html.contains("No disponible")));
        }
    }
}

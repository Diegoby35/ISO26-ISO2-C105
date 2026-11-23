package es.uclm.esi.iso2.cliente.web.administracion.agendas;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.agendas.RespuestaAgendaDiaria.TipoError;
import es.uclm.esi.iso2.servidor.administracion.agendas.ResultadoEventoAgenda;
import es.uclm.esi.iso2.servidor.agenda.medico.TipoEvento;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CU27 cliente - VistaAgendaDiariaHtml")
class VistaAgendaDiariaHtmlTest {

    @Test
    @DisplayName("Página de consulta muestra formulario y eventos")
    void pantallaConsultaConResultados() {
        // Preparar
        ResultadoEventoAgenda ev = new ResultadoEventoAgenda("EV-1", "DOC-101", LocalDate.of(2026, 11, 24),
                LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "Consulta periódica");
        RespuestaAgendaDiaria resp = RespuestaAgendaDiaria.lista(List.of(ev));

        // Ejecutar
        String html = VistaAgendaDiariaHtml.pantallaConsulta("ADMIN-1", "DOC-101", "2026-11-24", resp, "Aviso test");

        // Comprobar
        assertTrue(html.contains("CU27 - Gestión de agenda diaria de los médicos"));
        assertTrue(html.contains("DOC-101"));
        assertTrue(html.contains("EV-1"));
        assertTrue(html.contains("Consulta periódica"));
        assertTrue(html.contains("Aviso test"));
        assertTrue(html.contains("+ Añadir nuevo evento"));
    }

    @Test
    @DisplayName("Página de consulta sin eventos muestra mensaje informativo")
    void pantallaConsultaVacia() {
        // Preparar
        RespuestaAgendaDiaria resp = RespuestaAgendaDiaria.lista(List.of());

        // Ejecutar
        String html = VistaAgendaDiariaHtml.pantallaConsulta("ADMIN-1", "DOC-101", "2026-11-24", resp, null);

        // Comprobar
        assertTrue(html.contains("No hay eventos programados para este doctor"));
    }

    @Test
    @DisplayName("Página de creación y escape contra inyección XSS")
    void pantallaCrearEscapaXSS() {
        // Preparar
        FormularioEvento form = new FormularioEvento("<script>alert(1)</script>", "2026-11-24", "09:00", "10:00", "CONSULTA", "<b>xss</b>");
        RespuestaAgendaDiaria err = RespuestaAgendaDiaria.error(TipoError.CONFLICTO, "Conflicto solapamiento");

        // Ejecutar
        String html = VistaAgendaDiariaHtml.pantallaCrear("ADMIN-1", form, err);

        // Comprobar
        assertFalse(html.contains("<script>alert(1)</script>"));
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertTrue(html.contains("&lt;b&gt;xss&lt;/b&gt;"));
        assertTrue(html.contains("Conflicto solapamiento"));
    }

    @Test
    @DisplayName("Página de modificación y pantalla de error")
    void pantallaModificarYError() {
        // Preparar
        FormularioEvento form = new FormularioEvento("DOC-1", "2026-11-24", "10:00", "11:00", "GUARDIA", "Desc");

        // Ejecutar
        String htmlMod = VistaAgendaDiariaHtml.pantallaModificar("ADMIN-1", "EV-1", form, null);
        String htmlErr = VistaAgendaDiariaHtml.pantallaError("ADMIN-1", RespuestaAgendaDiaria.error(TipoError.VALIDACION, "No encontrado"));

        // Comprobar
        assertTrue(htmlMod.contains("Modificar evento de agenda"));
        assertTrue(htmlMod.contains("EV-1"));
        assertTrue(htmlErr.contains("No encontrado"));
    }
}

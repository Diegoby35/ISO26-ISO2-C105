package es.uclm.esi.iso2.cliente.web.administracion.listaespera;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.listaespera.RespuestaListaEspera.TipoError;
import es.uclm.esi.iso2.servidor.administracion.listaespera.ResultadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.ResultadoListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.EstadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

@DisplayName("CU28 cliente - Vista HTML de lista de espera")
class VistaListaEsperaHtmlTest {

    @Test
    @DisplayName("Acceso inicial muestra formulario con acción GET /lista-espera")
    void acceso() {
        // Ejecutar
        String html = VistaListaEsperaHtml.acceso();

        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("action=\"/lista-espera\"")),
                () -> assertTrue(html.contains("Consultar lista de espera")));
    }

    @Test
    @DisplayName("Listado muestra entradas ordenadas, botón retirar según DTO y escapa XSS")
    void listadoYSeguridad() {
        // Preparar
        ResultadoEntradaListaEspera activa = new ResultadoEntradaListaEspera(
                "LE-1", "PAC-1", "SOL-1", "RX-TORAX", Prioridad.URGENTE, "<script>alert(1)</script>",
                LocalDateTime.of(2026, 11, 29, 10, 0), EstadoEntradaListaEspera.ACTIVA, true, null);
        ResultadoEntradaListaEspera noRetirable = new ResultadoEntradaListaEspera(
                "LE-2", "PAC-2", "SOL-2", "TAC", Prioridad.ORDINARIA, "Normal",
                LocalDateTime.of(2026, 11, 29, 11, 0), EstadoEntradaListaEspera.RETIRADA, false, null);
        RespuestaListaEspera resp = RespuestaListaEspera.conLista(new ResultadoListaEspera(List.of(activa, noRetirable)));

        // Ejecutar
        String html = VistaListaEsperaHtml.listado("ADMVO-1", "<img src=x>", "RX", "URGENTE", resp, "Aviso OK", null);

        // Comprobar
        assertAll(
                () -> assertFalse(html.contains("<script>alert(1)</script>")),
                () -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")),
                () -> assertTrue(html.contains("&lt;img src=x&gt;")),
                () -> assertTrue(html.contains("Aviso OK")),
                () -> assertTrue(html.contains("action=\"/lista-espera/prioridad\"")),
                () -> assertTrue(html.contains("Cambiar prioridad")),
                () -> assertTrue(html.contains("action=\"/lista-espera/retirar\"")),
                () -> assertTrue(html.contains("RX-TORAX")));
    }

    @Test
    @DisplayName("Listado vacío o con error de permisos muestra mensaje claro")
    void listadoVacioYError() {
        String vacio = VistaListaEsperaHtml.listado("ADMVO-1", null, null, null,
                RespuestaListaEspera.conLista(new ResultadoListaEspera(List.of())), null,
                RespuestaListaEspera.error(TipoError.CONFLICTO, "Ya retirada"));
        String errorPerm = VistaListaEsperaHtml.listado("MED-1", null, null, null,
                RespuestaListaEspera.error(TipoError.PERMISOS, "Acceso denegado"), null, null);

        assertAll(
                () -> assertTrue(vacio.contains("No hay solicitudes en la lista de espera")),
                () -> assertTrue(vacio.contains("No se puede realizar la operación")),
                () -> assertTrue(vacio.contains("Ya retirada")),
                () -> assertTrue(errorPerm.contains("Sin permisos")),
                () -> assertTrue(errorPerm.contains("Acceso denegado")));
    }

    @Test
    @DisplayName("Formulario de alta conserva valores introducidos y muestra error de validación")
    void altaConErrorYValoresConservados() {
        // Preparar
        FormularioListaEspera form = new FormularioListaEspera("PAC-1", "SOL-X", "PREFERENTE", "<b>obs</b>");
        RespuestaListaEspera error = RespuestaListaEspera.error(TipoError.VALIDACION, "Solicitud inexistente");

        // Ejecutar
        String html = VistaListaEsperaHtml.alta("ADMVO-1", form, error);

        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("action=\"/lista-espera/alta\"")),
                () -> assertTrue(html.contains("Revise los datos")),
                () -> assertTrue(html.contains("Solicitud inexistente")),
                () -> assertTrue(html.contains("value=\"PAC-1\"")),
                () -> assertTrue(html.contains("value=\"SOL-X\"")),
                () -> assertTrue(html.contains("&lt;b&gt;obs&lt;/b&gt;")));
    }
}

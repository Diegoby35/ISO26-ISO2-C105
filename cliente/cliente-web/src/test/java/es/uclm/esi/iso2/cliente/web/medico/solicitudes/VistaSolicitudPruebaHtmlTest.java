package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaSolicitud.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;

@DisplayName("CU11 cliente - Vista HTML")
class VistaSolicitudPruebaHtmlTest {

    private static final TipoPrueba TAC = new TipoPrueba("TAC-ABD", "TAC abdominal", Modalidad.TAC,
            new RequisitosPrueba("Ayuno de 6 horas", true, true, "Comprobar alergia al contraste"));

    @Test
    @DisplayName("el formulario ofrece los tipos del catálogo y las tres prioridades")
    void formularioCompleto() {
        String html = VistaSolicitudPruebaHtml.formulario(List.of(TAC), null);

        assertTrue(html.contains("value=\"TAC-ABD\""));
        assertTrue(html.contains("value=\"URGENTE\""));
        assertTrue(html.contains("value=\"PREFERENTE\""));
        assertTrue(html.contains("value=\"ORDINARIA\""));
        assertFalse(html.contains("class=\"error\""));
    }

    @Test
    @DisplayName("muestra el error del último envío, distinguiendo permisos de datos")
    void muestraError() {
        String permisos = VistaSolicitudPruebaHtml.formulario(List.of(TAC),
                RespuestaSolicitud.error(TipoError.PERMISOS, "No autorizado"));
        String datos = VistaSolicitudPruebaHtml.formulario(List.of(TAC),
                RespuestaSolicitud.error(TipoError.VALIDACION, "Falta la justificación"));

        assertTrue(permisos.contains("Sin permisos") && permisos.contains("No autorizado"));
        assertTrue(datos.contains("Revise los datos") && datos.contains("Falta la justificación"));
    }

    @Test
    @DisplayName("escapa el HTML de los textos para evitar inyección de código")
    void escapaHtml() {
        String html = VistaSolicitudPruebaHtml.formulario(List.of(TAC),
                RespuestaSolicitud.error(TipoError.VALIDACION, "<script>alert(1)</script>"));

        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;"));
        assertEquals("&amp;&quot;&#39;", PaginaHtml.escapar("&\"'"));
        assertEquals("", PaginaHtml.escapar(null));
    }

    @Test
    @DisplayName("la confirmación muestra id, estado y requisitos para informar al paciente")
    void confirmacionConRequisitos() {
        String html = VistaSolicitudPruebaHtml.confirmacion(
                new ResultadoSolicitud("SOL-1", EstadoSolicitud.PENDIENTE, TAC.requisitos()));

        assertTrue(html.contains("SOL-1"));
        assertTrue(html.contains("PENDIENTE"));
        assertTrue(html.contains("Ayuno de 6 horas"));
        assertTrue(html.contains("contraste"));
        assertTrue(html.contains("consentimiento informado"));
        assertTrue(html.contains("Comprobar alergia al contraste"));
    }

    @Test
    @DisplayName("la confirmación de una prueba sin requisitos lo indica")
    void confirmacionSinRequisitos() {
        String html = VistaSolicitudPruebaHtml.confirmacion(
                new ResultadoSolicitud("SOL-2", EstadoSolicitud.PENDIENTE, RequisitosPrueba.ninguno()));

        assertTrue(html.contains("Sin requisitos especiales"));
    }
}

package es.uclm.esi.iso2.cliente.web.medico.consultainformes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.consultainformes.RespuestaConsulta.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.informe.EstadoInforme;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.integracion.pacs.EstudioImagen;
import es.uclm.esi.iso2.servidor.integracion.pacs.SerieImagen;
import es.uclm.esi.iso2.servidor.medico.consultainformes.InformeConsultado;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResultadoImagenes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResumenInforme;

/**
 * Tests de las páginas del CU19 con datos construidos a mano: marca de paciente de baja (D-37), escapado de lo que
 * escribe el médico, desplegable de tipos y plurales.
 */
@DisplayName("CU19 cliente - Páginas HTML de consulta de informes")
class VistaConsultaInformesHtmlTest {

    private static final LocalDateTime REALIZADA = LocalDateTime.of(2026, 12, 2, 9, 30);
    private static final FormularioBusqueda VACIO = new FormularioBusqueda("MED-1", null, null, null, null);
    private static final List<TipoPrueba> TIPOS = List.of(
            new TipoPrueba("RX", "Radiografía", Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno()),
            new TipoPrueba("ECO", "Ecografía", Modalidad.ECOGRAFIA, RequisitosPrueba.ninguno()));

    private static ResumenInforme resumen(boolean deBaja) {
        return new ResumenInforme("CITA-1", "PAC-1", deBaja, REALIZADA, "RX", "Radiografía", Modalidad.RADIOGRAFIA,
                "INF-1", 1, "MED-1", REALIZADA.plusHours(3));
    }

    private static Informe informe(String hallazgos) {
        return new Informe("INF-1", "CITA-1", "SOL-1", "PAC-1", 1, null, EstadoInforme.FIRMADO, hallazgos,
                "Normal", null, "MED-1", REALIZADA.plusHours(3), REALIZADA.plusHours(3));
    }

    @Test
    @DisplayName("la búsqueda marca el tipo elegido y, sin resultados, lo dice")
    void busquedaSinResultados() {
        // Ejecutar
        String html = VistaConsultaInformesHtml.busqueda(
                new FormularioBusqueda("MED-1", "", "", "", "ECO"), TIPOS, RespuestaConsulta.correcta(List.of()));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<option value=\"\">Todos</option>")),
                () -> assertTrue(html.contains("<option value=\"ECO\" selected>Ecografía</option>")),
                () -> assertTrue(html.contains("<option value=\"RX\">Radiografía</option>")),
                () -> assertTrue(html.contains(VistaConsultaInformesHtml.SIN_RESULTADOS)));
    }

    @Test
    @DisplayName("la tabla marca al paciente de baja y usa el singular con un solo informe")
    void tablaConPacienteDeBaja() {
        // Ejecutar
        String html = VistaConsultaInformesHtml.busqueda(VACIO, TIPOS,
                RespuestaConsulta.correcta(List.of(resumen(true))));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<p>1 informe, ")),
                () -> assertTrue(html.contains("<td>02/12/2026 09:30</td><td>PAC-1 (de baja)</td>")),
                () -> assertTrue(html.contains("Abrir informe")));
    }

    @Test
    @DisplayName("el informe escapa el texto, avisa de la baja y no habla de versiones si solo hay una")
    void informeEscapadoYConBaja() {
        // Ejecutar
        String html = VistaConsultaInformesHtml.informe("MED-1", RespuestaConsulta.correcta(
                new InformeConsultado(resumen(true), informe("<b>Nódulo</b>"), 1)));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("&lt;b&gt;Nódulo&lt;/b&gt;")),
                () -> assertFalse(html.contains("<b>Nódulo</b>")),
                () -> assertTrue(html.contains(VistaConsultaInformesHtml.AVISO_BAJA)),
                () -> assertTrue(html.contains("Recomendaciones: (vacío)")),
                () -> assertFalse(html.contains("versiones firmadas")));
    }

    @Test
    @DisplayName("las imágenes muestran el estudio con sus series, o el aviso si el PACS no responde")
    void imagenes() {
        // Preparar
        EstudioImagen estudio = new EstudioImagen("1.2.3", "CITA-1", "PAC-1", Modalidad.RADIOGRAFIA, REALIZADA,
                "Tórax PA", List.of(new SerieImagen("1.2.3.1", 1, "PA", 1)));
        // Ejecutar
        String conEstudio = VistaConsultaInformesHtml.imagenes("MED-1",
                RespuestaConsulta.correcta(ResultadoImagenes.conEstudio(resumen(false), estudio)));
        String sinPacs = VistaConsultaInformesHtml.imagenes("MED-1",
                RespuestaConsulta.correcta(ResultadoImagenes.pacsNoDisponible(resumen(false))));
        // Comprobar
        assertAll(
                () -> assertTrue(conEstudio.contains("1 imagen</p>")),
                () -> assertTrue(conEstudio.contains("<tr><td>1</td><td>PA</td><td>1</td><td>1.2.3.1</td></tr>")),
                () -> assertTrue(sinPacs.contains("no está disponible en este momento")),
                () -> assertFalse(sinPacs.contains("<table>")));
    }

    @Test
    @DisplayName("cada tipo de error tiene su título")
    void errores() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(VistaConsultaInformesHtml.informe("MED-1",
                        RespuestaConsulta.error(TipoError.PERMISOS, "x")).contains("Sin permisos")),
                () -> assertTrue(VistaConsultaInformesHtml.imagenes("MED-1",
                        RespuestaConsulta.error(TipoError.CONFLICTO, "x")).contains("No se puede mostrar")),
                () -> assertTrue(VistaConsultaInformesHtml.busqueda(VACIO, TIPOS,
                        RespuestaConsulta.error(TipoError.VALIDACION, "x")).contains("Revise los datos")));
    }
}

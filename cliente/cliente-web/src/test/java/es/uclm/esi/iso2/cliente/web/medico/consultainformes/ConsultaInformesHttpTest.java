package es.uclm.esi.iso2.cliente.web.medico.consultainformes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.medico.consultainformes.FabricaConsultaInformes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResultadoImagenes;

/**
 * Tests de la atención de peticiones HTTP del CU19 con el servicio real de la fábrica.
 */
@DisplayName("CU19 cliente - Atención de peticiones HTTP de consulta de informes")
class ConsultaInformesHttpTest {

    private final ConsultaInformesControlador controlador =
            new ConsultaInformesControlador(FabricaConsultaInformes.crearConDatosDeEjemplo());

    private String atender(String uri) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.get(uri);
        ConsultaInformesHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("sin médico solo muestra el formulario; con médico, la tabla de resultados")
    void busqueda() throws IOException {
        // Ejecutar
        String sinMedico = atender("/consulta-informes");
        String conMedico = atender("/consulta-informes?idMedico=MED-1");
        // Comprobar
        assertAll(
                () -> assertTrue(sinMedico.contains("<form method=\"get\" action=\"/consulta-informes\">")),
                () -> assertFalse(sinMedico.contains("<table>")),
                () -> assertTrue(conMedico.contains("<table>")),
                () -> assertTrue(conMedico.contains(
                        "href=\"/consulta-informes/informe?idMedico=MED-1&amp;idCita=CITA-CU19-1\"")));
    }

    @Test
    @DisplayName("los filtros erróneos muestran el error sin perder lo escrito")
    void busquedaConError() throws IOException {
        // Ejecutar
        String html = atender("/consulta-informes?idMedico=MED-1&desde=2026-12-08&hasta=2026-12-01");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Revise los datos")),
                () -> assertTrue(html.contains("value=\"2026-12-08\"")));
    }

    @Test
    @DisplayName("abre el informe vigente con el enlace a sus imágenes")
    void informe() throws IOException {
        // Ejecutar
        String html = atender("/consulta-informes/informe?idMedico=MED-1&idCita=CITA-CU19-2");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Informe de la prueba CITA-CU19-2")),
                () -> assertTrue(html.contains("Versión vigente 2")),
                () -> assertTrue(html.contains("hay 2 versiones firmadas")),
                () -> assertTrue(html.contains(
                        "href=\"/consulta-informes/imagenes?idMedico=MED-1&amp;idCita=CITA-CU19-2\"")));
    }

    @Test
    @DisplayName("muestra el estudio y sus series, o el aviso si el PACS no tiene imágenes")
    void imagenes() throws IOException {
        // Ejecutar
        String conEstudio = atender("/consulta-informes/imagenes?idMedico=MED-1&idCita=CITA-CU19-1");
        String sinEstudio = atender("/consulta-informes/imagenes?idMedico=MED-1&idCita=CITA-CU19-2");
        // Comprobar
        assertAll(
                () -> assertTrue(conEstudio.contains("Estudio 1.2.826.0.1.3680043.10.1019.1")),
                () -> assertTrue(conEstudio.contains("<td>Lateral</td>")),
                () -> assertTrue(conEstudio.contains(VistaConsultaInformesHtml.NOTA_VISOR)),
                () -> assertTrue(sinEstudio.contains(ResultadoImagenes.AVISO_SIN_ESTUDIO)));
    }

    @Test
    @DisplayName("un médico que no lleva al paciente ve el error de permisos, sin pistas de que la prueba existe")
    void pruebaAjena() throws IOException {
        // Ejecutar
        String informe = atender("/consulta-informes/informe?idMedico=MED-2&idCita=CITA-CU19-1");
        String imagenes = atender("/consulta-informes/imagenes?idMedico=MED-2&idCita=CITA-CU19-1");
        // Comprobar
        assertAll(
                () -> assertTrue(informe.contains("Sin permisos")),
                () -> assertTrue(informe.contains("no existe o no es de un paciente a su cargo")),
                () -> assertTrue(imagenes.contains("Sin permisos")));
    }

    @Test
    @DisplayName("las rutas de informe e imágenes sin cita vuelven a la búsqueda")
    void sinCita() throws IOException {
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(atender("/consulta-informes/informe?idMedico=MED-1")
                        .contains("Consultar informes e imágenes")),
                () -> assertTrue(atender("/consulta-informes/imagenes?idMedico=MED-1")
                        .contains("Consultar informes e imágenes")));
    }
}

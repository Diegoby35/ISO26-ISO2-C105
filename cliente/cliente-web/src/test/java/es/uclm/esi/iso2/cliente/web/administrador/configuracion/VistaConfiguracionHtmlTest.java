package es.uclm.esi.iso2.cliente.web.administrador.configuracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administrador.configuracion.RespuestaConfiguracion.TipoError;
import es.uclm.esi.iso2.servidor.administrador.configuracion.ResultadoConfiguracion;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;

/** Tests de la vista del CU32: lo que muestra cada pantalla y que escapa el texto que viene de fuera. */
@DisplayName("CU32 cliente - Vista de la configuración del sistema")
class VistaConfiguracionHtmlTest {

    private static final String PELIGROSO = "<script>alert(1)</script>";
    private static final TipoPrueba TAC = new TipoPrueba("TAC-ABD", "TAC abdominal", Modalidad.TAC,
            new RequisitosPrueba("Ayuno de 6 horas", true, true, ""));

    private static RespuestaConfiguracion configuracion(String aviso, TipoPrueba... tipos) {
        return RespuestaConfiguracion.correcta(new ResultadoConfiguracion(List.of(tipos), HorarioCitacion.deEjemplo(), aviso));
    }

    @Test
    @DisplayName("El acceso pide el administrador con un formulario GET")
    void acceso() {
        // Ejecutar
        String html = VistaConfiguracionHtml.acceso(null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<html lang=\"es\">")),
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/configuracion\">")),
                () -> assertTrue(html.contains("<label for=\"idAdministrador\">")));
    }

    @Test
    @DisplayName("El panel muestra el catálogo con su enlace para modificar y el horario vigente")
    void panel() {
        // Ejecutar
        String html = VistaConfiguracionHtml.panel("ADMIN-1", configuracion(null, TAC), null, null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<td>TAC-ABD</td><td>TAC abdominal</td><td>TAC</td><td>Ayuno de 6 horas</td>"
                        + "<td>Sí</td><td>Sí</td><td>-</td>")),
                () -> assertTrue(html.contains("href=\"/configuracion?idAdministrador=ADMIN-1&amp;codigo=TAC-ABD\"")),
                () -> assertTrue(html.contains("Vigente: lunes, martes, miércoles, jueves, viernes, de 08:00 a 20:00.")),
                () -> assertTrue(html.contains("<form method=\"post\" action=\"/configuracion/tipo-prueba\">")),
                () -> assertTrue(html.contains("<form method=\"post\" action=\"/configuracion/horario\">")),
                () -> assertTrue(html.contains("name=\"dia_MONDAY\" type=\"checkbox\" value=\"si\" style=\"width:auto\" checked>")),
                () -> assertTrue(html.contains("name=\"dia_SUNDAY\" type=\"checkbox\" value=\"si\" style=\"width:auto\">")),
                () -> assertTrue(html.contains("name=\"apertura\" type=\"time\" value=\"08:00\"")),
                () -> assertFalse(html.contains("role=\"alert\"")),
                () -> assertFalse(html.contains("role=\"status\"")));
    }

    @Test
    @DisplayName("Tras guardar muestra el aviso del servidor")
    void aviso() {
        // Ejecutar
        String html = VistaConfiguracionHtml.panel("ADMIN-1", configuracion("Tipo de prueba TAC-ABD modificado.", TAC),
                null, null, null);
        // Comprobar
        assertTrue(html.contains("<p class=\"aviso\" role=\"status\">Tipo de prueba TAC-ABD modificado.</p>"));
    }

    @Test
    @DisplayName("Con un tipo a modificar rellena el formulario y marca su modalidad y casillas")
    void formularioRelleno() {
        // Ejecutar
        String html = VistaConfiguracionHtml.panel("ADMIN-1", configuracion(null, TAC), null,
                FormularioTipoPrueba.desdeTipo(TAC), null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("name=\"codigo\" type=\"text\" value=\"TAC-ABD\"")),
                () -> assertTrue(html.contains("<option value=\"TAC\" selected>TAC</option>")),
                () -> assertTrue(html.contains("name=\"contraste\" type=\"checkbox\" value=\"si\" style=\"width:auto\" checked>")));
    }

    @Test
    @DisplayName("Un error de la acción se muestra con el horario que había escrito el administrador")
    void errorConLoEscrito() {
        // Preparar
        FormularioHorario escrito = new FormularioHorario(List.of("SATURDAY"), "14:00", "09:00");
        // Ejecutar
        String html = VistaConfiguracionHtml.panel("ADMIN-1", configuracion(null, TAC),
                RespuestaConfiguracion.error(TipoError.VALIDACION, "La hora de apertura debe ser anterior a la de cierre."),
                null, escrito);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<p class=\"error\" role=\"alert\"><strong>Revise los datos:</strong>")),
                () -> assertTrue(html.contains("name=\"apertura\" type=\"time\" value=\"14:00\"")),
                () -> assertTrue(html.contains("name=\"dia_SATURDAY\" type=\"checkbox\" value=\"si\" style=\"width:auto\" checked>")),
                () -> assertTrue(html.contains("name=\"dia_MONDAY\" type=\"checkbox\" value=\"si\" style=\"width:auto\">")));
    }

    @Test
    @DisplayName("Sin permisos solo muestra el error y un enlace para volver, sin la configuración")
    void sinPermisos() {
        // Ejecutar
        String html = VistaConfiguracionHtml.panel("MED-1",
                RespuestaConfiguracion.error(TipoError.PERMISOS, "Solo un administrador"), null, null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<strong>Sin permisos:</strong> Solo un administrador")),
                () -> assertTrue(html.contains("<a href=\"/configuracion\">Volver al acceso</a>")),
                () -> assertFalse(html.contains("<table>")),
                () -> assertFalse(html.contains("method=\"post\"")));
    }

    @Test
    @DisplayName("El error de conflicto tiene su propio título")
    void conflicto() {
        // Ejecutar
        String html = VistaConfiguracionHtml.panel("ADMIN-1", configuracion(null),
                RespuestaConfiguracion.error(TipoError.CONFLICTO, "No"), null, null);
        // Comprobar
        assertTrue(html.contains("<strong>No se puede realizar la operación:</strong>"));
    }

    @Test
    @DisplayName("ERR: escapa el texto que viene del administrador o del servidor")
    void escapaElTexto() {
        // Preparar
        TipoPrueba peligroso = new TipoPrueba(PELIGROSO, PELIGROSO, Modalidad.RESONANCIA,
                new RequisitosPrueba(PELIGROSO, false, false, PELIGROSO));
        RespuestaConfiguracion respuesta = RespuestaConfiguracion.correcta(new ResultadoConfiguracion(List.of(peligroso),
                new HorarioCitacion(EnumSet.of(DayOfWeek.MONDAY), LocalTime.of(9, 0), LocalTime.of(10, 0)), PELIGROSO));
        // Ejecutar
        String html = VistaConfiguracionHtml.panel(PELIGROSO, respuesta,
                RespuestaConfiguracion.error(TipoError.VALIDACION, PELIGROSO),
                new FormularioTipoPrueba(PELIGROSO, PELIGROSO, PELIGROSO, PELIGROSO, null, null, PELIGROSO), null);
        // Comprobar
        assertAll(
                () -> assertFalse(html.contains(PELIGROSO)),
                () -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")));
    }

    @Test
    @DisplayName("El enlace del menú lleva al panel del administrador")
    void enlace() {
        // Ejecutar y comprobar
        assertEquals("/configuracion?idAdministrador=ADMIN-1", VistaConfiguracionHtml.enlaceConfiguracion("ADMIN-1"));
    }
}

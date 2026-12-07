package es.uclm.esi.iso2.cliente.web.administracion.bajas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.bajas.RespuestaBajas.TipoError;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoBajaPaciente;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoPacientesActivos;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResumenPaciente;

/** Tests de la vista HTML del CU24: contenido, rutas de los formularios y escapado de todo texto externo. */
@DisplayName("CU24 cliente - Vista de bajas")
class VistaBajasHtmlTest {

    private static final String SCRIPT = "<script>alert(1)</script>";
    private static final String SCRIPT_ESCAPADO = "&lt;script&gt;alert(1)&lt;/script&gt;";
    private static final ResumenPaciente PACIENTE = new ResumenPaciente("PAC-1", "12345678Z", "Eva", "Ruiz");
    private static final ResumenPaciente MALICIOSO = new ResumenPaciente(SCRIPT, SCRIPT, SCRIPT, SCRIPT);

    private static RespuestaBajas<ResultadoBajaPaciente> confirmacion(ResumenPaciente paciente) {
        return RespuestaBajas.correcta(new ResultadoBajaPaciente(paciente, null, null, null));
    }

    @Nested
    @DisplayName("Listado")
    class Listado {

        @Test
        @DisplayName("CE: el acceso pide el administrativo y busca por GET")
        void acceso() {
            // Ejecutar
            String html = VistaBajasHtml.acceso();
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<form method=\"get\" action=\"/bajas\">")),
                    () -> assertTrue(html.contains("<label for=\"idAdministrativo\">")));
        }

        @Test
        @DisplayName("CE: muestra cada paciente activo con su enlace de baja y el buscador relleno")
        void conPacientes() {
            // Ejecutar
            String html = VistaBajasHtml.listado("ADMVO-1", "eva",
                    RespuestaBajas.correcta(new ResultadoPacientesActivos(List.of(PACIENTE))));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<td>PAC-1</td><td>12345678Z</td><td>Ruiz</td><td>Eva</td>")),
                    () -> assertTrue(html.contains("href=\"/bajas/confirmar?idAdministrativo=ADMVO-1&amp;idPaciente=PAC-1\"")),
                    () -> assertTrue(html.contains("name=\"filtro\" type=\"text\" value=\"eva\"")),
                    () -> assertTrue(html.contains("no borra la ficha")));
        }

        @Test
        @DisplayName("CE: sin pacientes lo dice, en lugar de una tabla vacía")
        void sinPacientes() {
            // Ejecutar
            String html = VistaBajasHtml.listado("ADMVO-1", null,
                    RespuestaBajas.correcta(new ResultadoPacientesActivos(List.of())));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("No hay ningún paciente activo")),
                    () -> assertFalse(html.contains("<table>")));
        }

        @Test
        @DisplayName("ERR: con un error de permisos no muestra el buscador y enlaza al acceso")
        void errorDePermisos() {
            // Ejecutar
            String html = VistaBajasHtml.listado("MED-1", null, RespuestaBajas.error(TipoError.PERMISOS, "No puede"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos")),
                    () -> assertFalse(html.contains("name=\"filtro\"")),
                    () -> assertTrue(html.contains("href=\"/bajas\"")));
        }
    }

    @Nested
    @DisplayName("Confirmación y resultado")
    class Confirmacion {

        @Test
        @DisplayName("CE: la confirmación muestra al paciente y envía por POST el paciente, el administrativo y el motivo")
        void confirmacionCorrecta() {
            // Ejecutar
            String html = VistaBajasHtml.confirmacion("ADMVO-1", confirmacion(PACIENTE), null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<form method=\"post\" action=\"/bajas/confirmar\">")),
                    () -> assertTrue(html.contains("<input type=\"hidden\" name=\"idPaciente\" value=\"PAC-1\">")),
                    () -> assertTrue(html.contains("value=\"ADMVO-1\"")),
                    () -> assertTrue(html.contains("<label for=\"motivo\">")),
                    () -> assertTrue(html.contains("maxlength=\"500\"")),
                    () -> assertTrue(html.contains("Eva Ruiz")),
                    () -> assertFalse(html.contains("role=\"alert\"")));
        }

        @Test
        @DisplayName("ERR: tras un rechazo muestra el error una vez y conserva el motivo escrito")
        void conRechazo() {
            // Ejecutar
            String html = VistaBajasHtml.confirmacion("ADMVO-1", confirmacion(PACIENTE), "Mi motivo",
                    RespuestaBajas.error(TipoError.VALIDACION, "Motivo no válido"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise los datos")),
                    () -> assertTrue(html.contains(">Mi motivo</textarea>")),
                    () -> assertEquals(1, html.split("role=\"alert\"", -1).length - 1));
        }

        @Test
        @DisplayName("ERR: si no se puede consultar al paciente, muestra el error y no el formulario")
        void pacienteNoValido() {
            // Ejecutar
            String html = VistaBajasHtml.confirmacion("ADMVO-1",
                    RespuestaBajas.error(TipoError.CONFLICTO, "Ya está de baja"), null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("No se puede realizar la operación")),
                    () -> assertFalse(html.contains("<form")),
                    () -> assertTrue(html.contains("Volver a los pacientes activos")));
        }

        @Test
        @DisplayName("CE: el resultado muestra el aviso, el paciente, la fecha y el motivo")
        void bajaHecha() {
            // Ejecutar
            String html = VistaBajasHtml.bajaHecha("ADMVO-1",
                    new ResultadoBajaPaciente(PACIENTE, LocalDate.of(2026, 12, 7), "Traslado", "Paciente PAC-1 dado de baja."));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("role=\"status\">Paciente PAC-1 dado de baja.")),
                    () -> assertTrue(html.contains("2026-12-07")),
                    () -> assertTrue(html.contains("Motivo: Traslado")),
                    () -> assertTrue(html.contains("href=\"/bajas?idAdministrativo=ADMVO-1\"")));
        }
    }

    @Nested
    @DisplayName("Escapado de texto externo")
    class Escapado {

        @Test
        @DisplayName("ERR: escapa los datos del paciente en el listado, la confirmación y el resultado")
        void datosDelPaciente() {
            // Ejecutar
            String listado = VistaBajasHtml.listado("ADMVO-1", SCRIPT,
                    RespuestaBajas.correcta(new ResultadoPacientesActivos(List.of(MALICIOSO))));
            String confirmacion = VistaBajasHtml.confirmacion(SCRIPT, confirmacion(MALICIOSO), SCRIPT, null);
            String hecha = VistaBajasHtml.bajaHecha(SCRIPT,
                    new ResultadoBajaPaciente(MALICIOSO, LocalDate.of(2026, 12, 7), SCRIPT, SCRIPT));
            // Comprobar
            assertAll(
                    () -> assertFalse(listado.contains(SCRIPT)),
                    () -> assertTrue(listado.contains(SCRIPT_ESCAPADO)),
                    () -> assertFalse(confirmacion.contains(SCRIPT)),
                    () -> assertTrue(confirmacion.contains(SCRIPT_ESCAPADO)),
                    () -> assertFalse(hecha.contains(SCRIPT)),
                    () -> assertTrue(hecha.contains(SCRIPT_ESCAPADO)));
        }

        @Test
        @DisplayName("ERR: escapa el mensaje de error")
        void mensajeDeError() {
            // Ejecutar
            String html = VistaBajasHtml.listado("ADMVO-1", null, RespuestaBajas.error(TipoError.PERMISOS, SCRIPT));
            // Comprobar
            assertAll(
                    () -> assertFalse(html.contains(SCRIPT)),
                    () -> assertTrue(html.contains(SCRIPT_ESCAPADO)));
        }

        @Test
        @DisplayName("CE: los enlaces codifican el administrativo y el paciente")
        void enlaces() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("/bajas?idAdministrativo=ADMVO+1", VistaBajasHtml.enlaceBajas("ADMVO 1")),
                    () -> assertEquals("/bajas/confirmar?idAdministrativo=A%26B&amp;idPaciente=PAC-1",
                            VistaBajasHtml.enlaceConfirmar("A&B", "PAC-1")));
        }
    }
}

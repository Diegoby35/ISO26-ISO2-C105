package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.pacientes.RespuestaPacientes.TipoError;
import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoListadoPacientes;
import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoPaciente;
import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/** Tests de la vista del CU23: lo que muestra cada pantalla y que escapa el texto que viene de fuera. */
@DisplayName("CU23 cliente - Vista de pacientes")
class VistaPacientesHtmlTest {

    private static final String PELIGROSO = "<script>alert(1)</script>";
    private static final FichaPaciente EVA = new FichaPaciente("PAC-1", new DocumentoIdentidad("12345678Z"), "Eva",
            "Ruiz", LocalDate.of(2000, 2, 29), "600000009", "eva@example.org");

    private static RespuestaPacientes<ResultadoListadoPacientes> listado(FichaPaciente... fichas) {
        return RespuestaPacientes.correcta(new ResultadoListadoPacientes(List.of(fichas)));
    }

    private static RespuestaPacientes<ResultadoPaciente> ficha(FichaPaciente ficha, String aviso) {
        return RespuestaPacientes.correcta(new ResultadoPaciente(ficha, aviso));
    }

    @Test
    @DisplayName("El acceso pide el administrativo con un formulario GET")
    void acceso() {
        // Ejecutar
        String html = VistaPacientesHtml.acceso();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<html lang=\"es\">")),
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/pacientes\">")),
                () -> assertTrue(html.contains("<label for=\"idAdministrativo\">")));
    }

    @Test
    @DisplayName("El listado muestra cada paciente con su enlace, sin datos de contacto (D-05)")
    void listadoConPacientes() {
        // Ejecutar
        String html = VistaPacientesHtml.listado("ADMVO-1", "ruiz", listado(EVA));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<td>PAC-1</td><td>12345678Z</td><td>Ruiz</td><td>Eva</td><td>2000-02-29</td>")),
                () -> assertTrue(html.contains("href=\"/pacientes/ficha?idAdministrativo=ADMVO-1&amp;idPaciente=PAC-1\"")),
                () -> assertTrue(html.contains("href=\"/pacientes/alta?idAdministrativo=ADMVO-1\"")),
                () -> assertTrue(html.contains("name=\"filtro\" type=\"text\" value=\"ruiz\"")),
                () -> assertFalse(html.contains("600000009")),
                () -> assertFalse(html.contains("eva@example.org")));
    }

    @Test
    @DisplayName("Sin resultados lo dice, en lugar de una tabla vacía")
    void listadoVacio() {
        // Ejecutar
        String html = VistaPacientesHtml.listado("ADMVO-1", "nadie", listado());
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("No hay ningún paciente con esos criterios.")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("Sin permisos el listado solo muestra el error y un enlace para volver")
    void listadoSinPermisos() {
        // Ejecutar
        String html = VistaPacientesHtml.listado("MED-1", null, RespuestaPacientes.error(TipoError.PERMISOS, "Solo administrativos"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<p class=\"error\" role=\"alert\"><strong>Sin permisos:</strong> Solo administrativos")),
                () -> assertTrue(html.contains("<a href=\"/pacientes\">Volver al acceso</a>")),
                () -> assertFalse(html.contains("<form")));
    }

    @Test
    @DisplayName("El alta es un formulario POST vacío con una etiqueta por campo, sin error")
    void altaVacia() {
        // Ejecutar
        String html = VistaPacientesHtml.alta("ADMVO-1", FormularioPaciente.vacio(), null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"post\" action=\"/pacientes/alta\">")),
                () -> assertTrue(html.contains("name=\"idAdministrativo\" type=\"text\" value=\"ADMVO-1\"")),
                () -> assertTrue(List.of("documento", "nombre", "apellidos", "fechaNacimiento", "telefono", "correo")
                        .stream().allMatch(campo -> html.contains("<label for=\"" + campo + "\">"))),
                () -> assertTrue(html.contains("name=\"fechaNacimiento\" type=\"date\" value=\"\"")),
                () -> assertFalse(html.contains("role=\"alert\"")));
    }

    @Test
    @DisplayName("Un alta rechazada muestra el error y lo que se había escrito")
    void altaRechazada() {
        // Ejecutar
        String html = VistaPacientesHtml.alta("ADMVO-1", FormularioPaciente.desdeFicha(EVA),
                RespuestaPacientes.error(TipoError.CONFLICTO, "Ya existe otro paciente"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<strong>No se puede realizar la operación:</strong> Ya existe otro paciente")),
                () -> assertTrue(html.contains("name=\"documento\" type=\"text\" value=\"12345678Z\"")),
                () -> assertTrue(html.contains("name=\"fechaNacimiento\" type=\"date\" value=\"2000-02-29\"")));
    }

    @Test
    @DisplayName("La ficha muestra el formulario relleno, el identificador fijo y el aviso si se acaba de guardar")
    void fichaGuardada() {
        // Ejecutar
        String html = VistaPacientesHtml.ficha("ADMVO-1", ficha(EVA, "Datos del paciente PAC-1 modificados."));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<p class=\"aviso\" role=\"status\">Datos del paciente PAC-1 modificados.</p>")),
                () -> assertTrue(html.contains("<form method=\"post\" action=\"/pacientes/ficha\">")),
                () -> assertTrue(html.contains("<input type=\"hidden\" name=\"idPaciente\" value=\"PAC-1\">")),
                () -> assertTrue(html.contains("name=\"telefono\" type=\"tel\" value=\"600000009\"")),
                () -> assertTrue(html.contains("name=\"correo\" type=\"text\" value=\"eva@example.org\"")),
                () -> assertTrue(html.contains("href=\"/pacientes?idAdministrativo=ADMVO-1\"")));
    }

    @Test
    @DisplayName("Una consulta de la ficha no muestra ningún aviso")
    void fichaSinAviso() {
        // Ejecutar y comprobar
        assertFalse(VistaPacientesHtml.ficha("ADMVO-1", ficha(EVA, null)).contains("role=\"status\""));
    }

    @Test
    @DisplayName("Una ficha que no se puede ver muestra el error y un enlace para volver, sin formulario")
    void fichaConError() {
        // Ejecutar
        String html = VistaPacientesHtml.ficha("ADMVO-1", RespuestaPacientes.error(TipoError.VALIDACION, "No existe"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<strong>Revise los datos:</strong> No existe")),
                () -> assertTrue(html.contains("Volver a los pacientes")),
                () -> assertFalse(html.contains("<form")));
    }

    @Test
    @DisplayName("Una modificación rechazada conserva el paciente y lo que se había escrito")
    void modificacionRechazada() {
        // Ejecutar
        String html = VistaPacientesHtml.modificacionRechazada("ADMVO-1", "PAC-1",
                new FormularioPaciente("MAL", "Eva", "", "", "", ""),
                RespuestaPacientes.error(TipoError.VALIDACION, "El DNI/NIE no es válido"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<strong>Revise los datos:</strong> El DNI/NIE no es válido")),
                () -> assertTrue(html.contains("name=\"idPaciente\" value=\"PAC-1\"")),
                () -> assertTrue(html.contains("name=\"documento\" type=\"text\" value=\"MAL\"")));
    }

    @Test
    @DisplayName("ERR: escapa el texto que viene del administrativo o del servidor en todas las pantallas")
    void escapaElTexto() {
        // Preparar
        FichaPaciente peligrosa = new FichaPaciente(PELIGROSO, new DocumentoIdentidad("12345678Z"), PELIGROSO, PELIGROSO,
                LocalDate.of(2000, 1, 1), PELIGROSO, PELIGROSO);
        FormularioPaciente formulario =
                new FormularioPaciente(PELIGROSO, PELIGROSO, PELIGROSO, PELIGROSO, PELIGROSO, PELIGROSO);
        RespuestaPacientes<ResultadoPaciente> rechazo = RespuestaPacientes.error(TipoError.VALIDACION, PELIGROSO);
        // Ejecutar
        List<String> paginas = List.of(
                VistaPacientesHtml.listado(PELIGROSO, PELIGROSO, listado(peligrosa)),
                VistaPacientesHtml.alta(PELIGROSO, formulario, rechazo),
                VistaPacientesHtml.ficha(PELIGROSO, ficha(peligrosa, PELIGROSO)),
                VistaPacientesHtml.ficha(PELIGROSO, rechazo),
                VistaPacientesHtml.modificacionRechazada(PELIGROSO, PELIGROSO, formulario, rechazo));
        // Comprobar
        for (String html : paginas) {
            assertAll(
                    () -> assertFalse(html.contains("<script")),
                    () -> assertTrue(html.contains("&lt;script&gt;")));
        }
    }

    @Test
    @DisplayName("Los enlaces llevan al listado y a la ficha")
    void enlaces() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("/pacientes?idAdministrativo=ADMVO-1", VistaPacientesHtml.enlacePacientes("ADMVO-1")),
                () -> assertEquals("/pacientes/ficha?idAdministrativo=A+1&amp;idPaciente=P%261",
                        VistaPacientesHtml.enlaceFicha("A 1", "P&1")));
    }
}

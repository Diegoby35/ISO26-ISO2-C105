package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

@DisplayName("CU23 cliente - Vistas HTML de pacientes")
class VistaPacientesHtmlTest {

    @Test
    @DisplayName("El listado ofrece alta y modificación de fichas")
    void listadoYFormulario() {
        // Preparar
        FichaPaciente paciente = new FichaPaciente(
                "PAC-1", "00000000T", "Ana", "Ejemplo", LocalDate.of(1980, 1, 1), "", "");

        // Ejecutar
        String html = VistaPacientesHtml.listado("ADM-1", RespuestaPaciente.lista(List.of(paciente)));

        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Gestión de pacientes")),
                () -> assertTrue(html.contains("Dar de alta")),
                () -> assertTrue(html.contains("Modificar")),
                () -> assertTrue(html.contains("action=\"/pacientes/alta\"")),
                () -> assertTrue(html.contains("idUsuarioAdmin")));
    }

    @Test
    @DisplayName("El acceso inicial pide el identificador simulado antes de consultar")
    void accesoInicial() {
        // Ejecutar
        String html = VistaPacientesHtml.acceso();

        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("method=\"get\"")),
                () -> assertTrue(html.contains("Administrativo (identificador del SSO simulado)")),
                () -> assertTrue(html.contains("Consultar pacientes")));
    }

    @Test
    @DisplayName("Escapa los datos del paciente en texto y atributos HTML")
    void escapaDatos() {
        // Preparar
        FichaPaciente paciente = new FichaPaciente(
                "PAC-<1>", "00000000T", "<script>alert(1)</script>", "Ejemplo",
                LocalDate.of(1980, 1, 1), "", "");

        // Ejecutar
        String html = VistaPacientesHtml.listado("ADM-1", RespuestaPaciente.lista(List.of(paciente)));

        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")),
                () -> assertTrue(html.contains("PAC-&lt;1&gt;")),
                () -> assertFalse(html.contains("<script>alert(1)</script>")));
    }
}

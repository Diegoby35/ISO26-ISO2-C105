package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;

/**
 * Tests de la atención de peticiones HTTP del CU23, con el {@code HttpExchange} falso común y el servicio real
 * de la fábrica con una fecha fija.
 */
@DisplayName("CU23 cliente - Atención de peticiones HTTP de pacientes")
class PacientesHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 25).atTime(9, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final String EVA = "documento=12345678Z&nombre=Eva&apellidos=Ruiz+Gil&fechaNacimiento=2000-02-29"
            + "&telefono=600000009&correo=eva%40example.org";

    private final PacientesControlador controlador = new PacientesControlador(
            FabricaGestionPacientes.crear(FabricaGestionPacientes.repositorioDeEjemplo(), RELOJ));

    private String html(IntercambioFalso intercambio) throws IOException {
        PacientesHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin administrativo muestra el acceso, sin ningún paciente")
    void acceso() throws IOException {
        // Ejecutar
        String html = html(IntercambioFalso.get("/pacientes"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Ver los pacientes")),
                () -> assertFalse(html.contains("PAC-1")));
    }

    @Test
    @DisplayName("GET con administrativo muestra los pacientes, y con filtro solo los que lo cumplen")
    void listado() throws IOException {
        // Ejecutar
        String todos = html(IntercambioFalso.get("/pacientes?idAdministrativo=ADMVO-1"));
        String filtrados = html(IntercambioFalso.get("/pacientes?idAdministrativo=ADMVO-1&filtro=sof%C3%ADa"));
        // Comprobar
        assertAll(
                () -> assertTrue(todos.contains("<td>PAC-1</td>") && todos.contains("<td>PAC-3</td>")),
                () -> assertTrue(filtrados.contains("<td>PAC-3</td>")),
                () -> assertFalse(filtrados.contains("<td>PAC-1</td>")));
    }

    @Test
    @DisplayName("GET /alta muestra el formulario vacío")
    void formularioDeAlta() throws IOException {
        // Ejecutar y comprobar
        assertTrue(html(IntercambioFalso.get("/pacientes/alta?idAdministrativo=ADMVO-1"))
                .contains("name=\"documento\" type=\"text\" value=\"\""));
    }

    @Test
    @DisplayName("POST /alta da de alta, muestra la ficha con el aviso y el paciente aparece en el listado")
    void alta() throws IOException {
        // Ejecutar
        String ficha = html(IntercambioFalso.post("/pacientes/alta", "idAdministrativo=ADMVO-1&" + EVA));
        String listado = html(IntercambioFalso.get("/pacientes?idAdministrativo=ADMVO-1&filtro=Ruiz"));
        // Comprobar
        assertAll(
                () -> assertTrue(ficha.contains("dado de alta.")),
                () -> assertTrue(ficha.contains("action=\"/pacientes/ficha\"")),
                () -> assertTrue(listado.contains("<td>12345678Z</td><td>Ruiz Gil</td><td>Eva</td>")));
    }

    @Test
    @DisplayName("POST /alta con un error vuelve al formulario con el mensaje y lo escrito, y no da de alta")
    void altaConError() throws IOException {
        // Ejecutar
        String html = html(IntercambioFalso.post("/pacientes/alta",
                "idAdministrativo=ADMVO-1&" + EVA.replace("12345678Z", "12345678A")));
        String listado = html(IntercambioFalso.get("/pacientes?idAdministrativo=ADMVO-1&filtro=Ruiz"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Revise los datos")),
                () -> assertTrue(html.contains("value=\"12345678A\"") && html.contains("value=\"Ruiz Gil\"")),
                () -> assertTrue(listado.contains("No hay ningún paciente")));
    }

    @Test
    @DisplayName("POST /alta con el DNI/NIE de otro paciente muestra el conflicto")
    void altaRepetida() throws IOException {
        // Ejecutar y comprobar
        assertTrue(html(IntercambioFalso.post("/pacientes/alta",
                "idAdministrativo=ADMVO-1&" + EVA.replace("12345678Z", "00000000T")))
                .contains("No se puede realizar la operación"));
    }

    @Test
    @DisplayName("GET /ficha muestra el formulario del paciente; si no existe, el error")
    void ficha() throws IOException {
        // Ejecutar
        String existe = html(IntercambioFalso.get("/pacientes/ficha?idAdministrativo=ADMVO-1&idPaciente=PAC-1"));
        String noExiste = html(IntercambioFalso.get("/pacientes/ficha?idAdministrativo=ADMVO-1&idPaciente=PAC-9"));
        // Comprobar
        assertAll(
                () -> assertTrue(existe.contains("value=\"Ana\"")),
                () -> assertTrue(noExiste.contains("No existe ningún paciente")));
    }

    @Test
    @DisplayName("POST /ficha modifica al paciente y el cambio se ve en el listado")
    void modificar() throws IOException {
        // Ejecutar
        String ficha = html(IntercambioFalso.post("/pacientes/ficha", "idAdministrativo=ADMVO-1&idPaciente=PAC-2&" + EVA));
        String listado = html(IntercambioFalso.get("/pacientes?idAdministrativo=ADMVO-1"));
        // Comprobar
        assertAll(
                () -> assertTrue(ficha.contains("Datos del paciente PAC-2 modificados.")),
                () -> assertTrue(listado.contains("<td>PAC-2</td><td>12345678Z</td><td>Ruiz Gil</td>")),
                () -> assertFalse(listado.contains("Ejemplo Dos")));
    }

    @Test
    @DisplayName("POST /ficha con un error vuelve al formulario con lo escrito y no cambia la ficha")
    void modificarConError() throws IOException {
        // Ejecutar
        String html = html(IntercambioFalso.post("/pacientes/ficha",
                "idAdministrativo=ADMVO-1&idPaciente=PAC-2&" + EVA.replace("2000-02-29", "2026-11-26")));
        String ficha = html(IntercambioFalso.get("/pacientes/ficha?idAdministrativo=ADMVO-1&idPaciente=PAC-2"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("no puede ser futura")),
                () -> assertTrue(html.contains("value=\"2026-11-26\"") && html.contains("name=\"idPaciente\" value=\"PAC-2\"")),
                () -> assertTrue(ficha.contains("value=\"Luis\"")));
    }

    @Test
    @DisplayName("Quien no es administrativo recibe el error de permisos en todas las rutas y no ve ni cambia nada")
    void sinPermisos() throws IOException {
        // Ejecutar
        String listado = html(IntercambioFalso.get("/pacientes?idAdministrativo=MED-1"));
        String ficha = html(IntercambioFalso.get("/pacientes/ficha?idAdministrativo=MED-1&idPaciente=PAC-1"));
        String alta = html(IntercambioFalso.post("/pacientes/alta", "idAdministrativo=MED-1&" + EVA));
        String cambio = html(IntercambioFalso.post("/pacientes/ficha", "idAdministrativo=MED-1&idPaciente=PAC-1&" + EVA));
        String despues = html(IntercambioFalso.get("/pacientes?idAdministrativo=ADMVO-1"));
        // Comprobar
        assertAll(
                () -> assertTrue(listado.contains("Sin permisos") && !listado.contains("<table>")),
                () -> assertTrue(ficha.contains("Sin permisos") && !ficha.contains("Ana")),
                () -> assertTrue(alta.contains("Sin permisos")),
                () -> assertTrue(cambio.contains("Sin permisos")),
                () -> assertFalse(despues.contains("Ruiz Gil")));
    }

    @Test
    @DisplayName("Un GET con datos a /alta o /ficha no guarda nada")
    void getNoGuarda() throws IOException {
        // Ejecutar
        html(IntercambioFalso.get("/pacientes/alta?idAdministrativo=ADMVO-1&" + EVA));
        html(IntercambioFalso.get("/pacientes/ficha?idAdministrativo=ADMVO-1&idPaciente=PAC-1&" + EVA));
        // Comprobar
        assertFalse(html(IntercambioFalso.get("/pacientes?idAdministrativo=ADMVO-1")).contains("Ruiz Gil"));
    }
}

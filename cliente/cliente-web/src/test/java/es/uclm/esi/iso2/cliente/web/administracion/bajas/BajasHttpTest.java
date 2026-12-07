package es.uclm.esi.iso2.cliente.web.administracion.bajas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administracion.bajas.FabricaBajaPacientes;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;

/**
 * Tests de la atención de peticiones HTTP del CU24, con el {@code HttpExchange} falso común y el servicio real
 * de la fábrica con una fecha fija.
 */
@DisplayName("CU24 cliente - Atención de peticiones HTTP de bajas")
class BajasHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 7).atTime(9, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private IPacienteRepository pacientes;
    private BajasControlador controlador;

    @BeforeEach
    void setUp() {
        pacientes = FabricaGestionPacientes.repositorioDeEjemplo();
        controlador = new BajasControlador(FabricaBajaPacientes.crear(pacientes, RELOJ));
    }

    private String html(IntercambioFalso intercambio) throws IOException {
        BajasHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Nested
    @DisplayName("Búsqueda de pacientes activos")
    class Busqueda {

        @Test
        @DisplayName("GET sin administrativo muestra el acceso, sin ningún paciente")
        void acceso() throws IOException {
            // Ejecutar
            String html = html(IntercambioFalso.get("/bajas"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Buscar pacientes")),
                    () -> assertFalse(html.contains("PAC-1")));
        }

        @Test
        @DisplayName("GET con administrativo muestra los activos con su enlace de baja, y con filtro solo los que lo cumplen")
        void listado() throws IOException {
            // Ejecutar
            String todos = html(IntercambioFalso.get("/bajas?idAdministrativo=ADMVO-1"));
            String filtrados = html(IntercambioFalso.get("/bajas?idAdministrativo=ADMVO-1&filtro=sof%C3%ADa"));
            // Comprobar
            assertAll(
                    () -> assertTrue(todos.contains("<td>PAC-1</td>") && todos.contains("<td>PAC-3</td>")),
                    () -> assertTrue(todos.contains("/bajas/confirmar?idAdministrativo=ADMVO-1&amp;idPaciente=PAC-1")),
                    () -> assertTrue(filtrados.contains("<td>PAC-3</td>")),
                    () -> assertFalse(filtrados.contains("<td>PAC-1</td>")));
        }

        @Test
        @DisplayName("ERR: un usuario que no es administrativo ve el error de permisos y ningún paciente")
        void sinPermisos() throws IOException {
            // Ejecutar
            String html = html(IntercambioFalso.get("/bajas?idAdministrativo=MED-1"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos")),
                    () -> assertFalse(html.contains("<td>PAC-1</td>")));
        }
    }

    @Nested
    @DisplayName("Confirmación y baja")
    class Baja {

        @Test
        @DisplayName("GET a /confirmar muestra al paciente y pide el motivo, pero no lo da de baja")
        void confirmacionNoDaDeBaja() throws IOException {
            // Ejecutar
            String html = html(IntercambioFalso.get("/bajas/confirmar?idAdministrativo=ADMVO-1&idPaciente=PAC-1&motivo=X"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Confirmar la baja")),
                    () -> assertTrue(html.contains("Ana Ejemplo Uno")),
                    () -> assertTrue(html.contains("method=\"post\" action=\"/bajas/confirmar\"")),
                    () -> assertFalse(pacientes.buscarBaja("PAC-1").isPresent()));
        }

        @Test
        @DisplayName("POST a /confirmar da de baja y el paciente deja de salir en el listado")
        void baja() throws IOException {
            // Ejecutar
            String html = html(IntercambioFalso.post("/bajas/confirmar",
                    "idAdministrativo=ADMVO-1&idPaciente=PAC-1&motivo=Traslado+a+otra+comunidad"));
            String listado = html(IntercambioFalso.get("/bajas?idAdministrativo=ADMVO-1"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Paciente dado de baja")),
                    () -> assertTrue(html.contains("Traslado a otra comunidad")),
                    () -> assertTrue(html.contains("2026-12-07")),
                    () -> assertTrue(pacientes.buscarBaja("PAC-1").isPresent()),
                    () -> assertFalse(listado.contains("<td>PAC-1</td>")));
        }

        @Test
        @DisplayName("ERR: sin motivo vuelve a la confirmación con el error, sin dar de baja")
        void sinMotivo() throws IOException {
            // Ejecutar
            String html = html(IntercambioFalso.post("/bajas/confirmar", "idAdministrativo=ADMVO-1&idPaciente=PAC-1&motivo=+"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise los datos")),
                    () -> assertTrue(html.contains("name=\"motivo\"")),
                    () -> assertTrue(html.contains("Ana Ejemplo Uno")),
                    () -> assertFalse(pacientes.buscarBaja("PAC-1").isPresent()));
        }

        @Test
        @DisplayName("ERR: un motivo demasiado largo vuelve a la confirmación con lo que se había escrito")
        void motivoLargo() throws IOException {
            // Preparar
            String motivo = "m".repeat(501);
            // Ejecutar
            String html = html(IntercambioFalso.post("/bajas/confirmar",
                    "idAdministrativo=ADMVO-1&idPaciente=PAC-2&motivo=" + motivo));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise los datos")),
                    () -> assertTrue(html.contains(">" + motivo + "</textarea>")),
                    () -> assertFalse(pacientes.buscarBaja("PAC-2").isPresent()));
        }

        @Test
        @DisplayName("ERR: dar de baja dos veces muestra el conflicto una sola vez y sin formulario")
        void bajaRepetida() throws IOException {
            // Preparar
            html(IntercambioFalso.post("/bajas/confirmar", "idAdministrativo=ADMVO-1&idPaciente=PAC-1&motivo=Primera"));
            // Ejecutar
            String html = html(IntercambioFalso.post("/bajas/confirmar",
                    "idAdministrativo=ADMVO-1&idPaciente=PAC-1&motivo=Segunda"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("No se puede realizar la operación")),
                    () -> assertEquals(1, html.split("role=\"alert\"", -1).length - 1),
                    () -> assertFalse(html.contains("<textarea")),
                    () -> assertEquals("Primera", pacientes.buscarBaja("PAC-1").orElseThrow().motivo()));
        }

        @Test
        @DisplayName("ERR: sin permisos, la baja muestra solo el error de permisos y no da de baja")
        void bajaSinPermisos() throws IOException {
            // Ejecutar
            String html = html(IntercambioFalso.post("/bajas/confirmar", "idAdministrativo=MED-1&idPaciente=PAC-1&motivo=X"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos")),
                    () -> assertEquals(1, html.split("role=\"alert\"", -1).length - 1),
                    () -> assertFalse(html.contains("Ana Ejemplo Uno")),
                    () -> assertFalse(pacientes.buscarBaja("PAC-1").isPresent()));
        }

        @Test
        @DisplayName("ERR: la confirmación de un paciente que no existe muestra el error y el enlace para volver")
        void pacienteInexistente() throws IOException {
            // Ejecutar
            String html = html(IntercambioFalso.get("/bajas/confirmar?idAdministrativo=ADMVO-1&idPaciente=PAC-9"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise los datos")),
                    () -> assertTrue(html.contains("Volver a los pacientes activos")),
                    () -> assertFalse(html.contains("<textarea")));
        }
    }
}

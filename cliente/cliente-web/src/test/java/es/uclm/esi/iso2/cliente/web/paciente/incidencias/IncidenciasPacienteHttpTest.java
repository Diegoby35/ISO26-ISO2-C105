package es.uclm.esi.iso2.cliente.web.paciente.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.notificacion.AvisoAdmisionSimulado;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;
import es.uclm.esi.iso2.servidor.paciente.incidencias.FabricaComunicacionIncidencias;

/**
 * Tests de la atención de peticiones HTTP del CU08 (paciente), con el {@code HttpExchange} falso común y el servicio
 * real de la fábrica con una fecha fija (11/12/2026 10:00): PAC-3 tiene una consulta realizada el 08/12 con una
 * incidencia abierta y otra cerrada, y una consulta el 17/12.
 */
@DisplayName("CU08 cliente - Atención de peticiones HTTP de la comunicación de incidencias (paciente)")
class IncidenciasPacienteHttpTest {

    private static final String PACIENTE = FabricaComunicacionIncidencias.PACIENTE_EJEMPLO;
    private static final String CITA = FabricaComunicacionIncidencias.CONSULTA_FUTURA;
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 11).atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final AvisoAdmisionSimulado admision = new AvisoAdmisionSimulado();
    private final IncidenciasPacienteControlador controlador = new IncidenciasPacienteControlador(
            FabricaComunicacionIncidencias.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                    new IncidenciaPacienteRepositoryEnMemoria(), FabricaHistorialPruebas.registroPacientesDeEjemplo(),
                    admision, RELOJ));

    private IntercambioFalso atender(IntercambioFalso intercambio) throws IOException {
        IncidenciasPacienteHttp.atender(intercambio, controlador);
        return intercambio;
    }

    private String get(String uri) throws IOException {
        IntercambioFalso intercambio = atender(IntercambioFalso.get(uri));
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    private IntercambioFalso post(String cuerpo) throws IOException {
        return atender(IntercambioFalso.post(IncidenciasPacienteHttp.RUTA_COMUNICAR, cuerpo));
    }

    /** Identificador de envío que trae la página, como lo reenviaría el navegador. */
    private static String clave(String html) {
        Matcher m = Pattern.compile("name=\"claveEnvio\" value=\"([^\"]+)\"").matcher(html);
        assertTrue(m.find());
        return m.group(1);
    }

    @Nested
    @DisplayName("CA1 - El paciente comunica la incidencia y se avisa a Admisión")
    class Comunicar {

        @Test
        @DisplayName("GET sin paciente muestra el acceso; con paciente, el formulario, sus incidencias y sus citas")
        void consultar() throws IOException {
            // Ejecutar
            String acceso = get(IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE);
            String pagina = get(IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE + "?idPaciente=" + PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertTrue(acceso.contains("name=\"idPaciente\"")),
                    () -> assertFalse(acceso.contains("Mis incidencias")),
                    () -> assertTrue(pagina.contains("action=\"" + IncidenciasPacienteHttp.RUTA_COMUNICAR + "\"")),
                    () -> assertTrue(pagina.contains("Mis incidencias (2)")),
                    () -> assertTrue(pagina.contains("Mis citas (2)")),
                    () -> assertFalse(pagina.contains(" selected>17/12")));
        }

        @Test
        @DisplayName("GET con idCita deja esa cita elegida en el formulario")
        void citaElegida() throws IOException {
            // Ejecutar
            String pagina = get(IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE + "?idPaciente=" + PACIENTE
                    + "&idCita=" + CITA);
            // Comprobar
            assertTrue(pagina.contains("<option value=\"" + CITA + "\" selected>"));
        }

        @Test
        @DisplayName("POST correcto avisa a Admisión y redirige (303) a la página del paciente con el aviso")
        void comunica() throws IOException {
            // Preparar
            String clave = clave(get(IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE + "?idPaciente=" + PACIENTE));
            // Ejecutar
            IntercambioFalso respuesta = post("idPaciente=" + PACIENTE + "&idCita=" + CITA
                    + "&tipo=INSTALACIONES&descripcion=No+hay+rampa&claveEnvio=" + clave);
            String destino = respuesta.getResponseHeaders().getFirst("Location");
            String pagina = get(destino);
            // Comprobar
            assertAll(
                    () -> assertEquals(303, respuesta.getResponseCode()),
                    () -> assertEquals(IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE + "?idPaciente=PAC-3&comunicada=si",
                            destino),
                    () -> assertEquals(1, admision.avisos().size()),
                    () -> assertTrue(pagina.contains(IncidenciasPacienteHttp.AVISO_COMUNICADA)),
                    () -> assertTrue(pagina.contains("Mis incidencias (3)")),
                    () -> assertTrue(pagina.contains("No hay rampa")));
        }

        @Test
        @DisplayName("ERR: el mismo formulario enviado dos veces muestra el error y no avisa otra vez")
        void dobleEnvio() throws IOException {
            // Preparar
            String cuerpo = "idPaciente=" + PACIENTE + "&idCita=" + CITA + "&tipo=OTRA&descripcion=D&claveEnvio="
                    + clave(get(IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE + "?idPaciente=" + PACIENTE));
            post(cuerpo);
            // Ejecutar
            IntercambioFalso segunda = post(cuerpo);
            // Comprobar
            assertAll(
                    () -> assertEquals(200, segunda.getResponseCode()),
                    () -> assertTrue(segunda.html().contains("se envió dos veces")),
                    () -> assertEquals(1, admision.avisos().size()));
        }

        @Test
        @DisplayName("ERR: con datos que faltan vuelve al formulario con el error y lo escrito, y un identificador nuevo")
        void errorConservaLoEscrito() throws IOException {
            // Ejecutar
            IntercambioFalso respuesta = post("idPaciente=" + PACIENTE + "&idCita=" + CITA
                    + "&tipo=&descripcion=%3Cb%3EEscrito%3C%2Fb%3E&claveEnvio=K-USADA");
            // Comprobar
            String html = respuesta.html();
            assertAll(
                    () -> assertEquals(200, respuesta.getResponseCode()),
                    () -> assertTrue(html.contains("Revise los datos")),
                    () -> assertTrue(html.contains("Indique el tipo de incidencia.")),
                    () -> assertTrue(html.contains("&lt;b&gt;Escrito&lt;/b&gt;</textarea>")),
                    () -> assertTrue(html.contains("<option value=\"" + CITA + "\" selected>")),
                    () -> assertFalse(html.contains("K-USADA")),
                    () -> assertTrue(admision.avisos().isEmpty()));
        }

        @Test
        @DisplayName("ERR: la cita de otro paciente muestra el error de permisos sin salir de su página")
        void citaAjena() throws IOException {
            // Ejecutar
            IntercambioFalso respuesta = post("idPaciente=" + PACIENTE + "&idCita="
                    + FabricaComunicacionIncidencias.CITA_DE_OTRO_PACIENTE + "&tipo=OTRA&descripcion=D&claveEnvio=K");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.html().contains("La cita no existe o no es suya.")),
                    () -> assertTrue(respuesta.html().contains("Mis incidencias (2)")));
        }

        @Test
        @DisplayName("ERR: un GET a la ruta de comunicar no comunica nada; un POST sin paciente muestra el acceso")
        void getNoComunica() throws IOException {
            // Ejecutar
            String html = get(IncidenciasPacienteHttp.RUTA_COMUNICAR + "?idPaciente=" + PACIENTE + "&idCita=" + CITA
                    + "&tipo=OTRA&descripcion=D&claveEnvio=K");
            IntercambioFalso sinPaciente = post("idCita=" + CITA);
            // Comprobar
            assertAll(
                    () -> assertTrue(admision.avisos().isEmpty()),
                    () -> assertTrue(html.contains("Mis incidencias (2)")),
                    () -> assertTrue(sinPaciente.html().contains("name=\"idPaciente\"")),
                    () -> assertFalse(sinPaciente.html().contains("Mis incidencias")));
        }
    }

    @Nested
    @DisplayName("CA2 - El paciente ve el estado de sus incidencias")
    class Estado {

        @Test
        @DisplayName("CE: la abierta está pendiente de revisar y la cerrada muestra la respuesta de Admisión")
        void estado() throws IOException {
            // Ejecutar
            String html = get(IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE + "?idPaciente=" + PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<td>Abierta</td><td>Pendiente de revisar</td>")),
                    () -> assertTrue(html.contains("<td>Cerrada</td><td>Hemos añadido ese aviso")));
        }

        @Test
        @DisplayName("ERR: quien no es un paciente ve el error de permisos y el enlace al acceso")
        void sinPermisos() throws IOException {
            // Ejecutar
            String html = get(IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE + "?idPaciente=MED-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos")),
                    () -> assertTrue(html.contains("Volver al acceso")));
        }
    }
}

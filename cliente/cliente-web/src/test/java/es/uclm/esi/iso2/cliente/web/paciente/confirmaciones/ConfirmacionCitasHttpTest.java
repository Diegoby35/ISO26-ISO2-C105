package es.uclm.esi.iso2.cliente.web.paciente.confirmaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ConfirmacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.FabricaConfirmacionCitas;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/**
 * Tests de la atención de peticiones HTTP del CU02, con el {@code HttpExchange} falso común y el servicio real de
 * la fábrica con una fecha fija (8/12/2026 10:00). Las citas de ejemplo por confirmar son la consulta del 17/12
 * (fila 1) y la ecografía del 20/12 (fila 3); la del 19/12 (fila 2) ya está confirmada.
 */
@DisplayName("CU02 cliente - Atención de peticiones HTTP de la confirmación de citas")
class ConfirmacionCitasHttpTest {

    private static final String PACIENTE = FabricaConfirmacionCitas.PACIENTE_EJEMPLO;
    private static final String CONSULTA = FabricaConfirmacionCitas.CONSULTA_POR_CONFIRMAR;
    private static final String PRUEBA = FabricaConfirmacionCitas.PRUEBA_POR_CONFIRMAR;
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 8).atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final ConfirmacionCitasControlador controlador = new ConfirmacionCitasControlador(
            FabricaConfirmacionCitas.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                    new ConfirmacionCitaRepositoryEnMemoria(), FabricaHistorialPruebas.registroPacientesDeEjemplo(),
                    RELOJ));

    private String atender(IntercambioFalso intercambio) throws IOException {
        ConfirmacionCitasHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    private String get(String uri) throws IOException {
        return atender(IntercambioFalso.get(uri));
    }

    private String post(String cuerpo) throws IOException {
        return atender(IntercambioFalso.post(ConfirmacionCitasHttp.RUTA_CONFIRMAR, cuerpo));
    }

    @Nested
    @DisplayName("CA1 - El paciente confirma desde su agenda")
    class DesdeLaAgenda {

        @Test
        @DisplayName("GET sin paciente muestra el acceso; con paciente, su agenda con una casilla por cita sin confirmar")
        void accesoYAgenda() throws IOException {
            // Ejecutar
            String acceso = get(ConfirmacionCitasHttp.RUTA_CONFIRMAR_CITAS);
            String agenda = get(VistaConfirmacionCitasHtml.enlaceConfirmarCitas(PACIENTE));
            // Comprobar
            assertAll(
                    () -> assertTrue(acceso.contains("Ver mis citas")),
                    () -> assertFalse(acceso.contains("<table>")),
                    () -> assertTrue(agenda.contains("Mis citas pendientes (3)")),
                    () -> assertTrue(agenda.contains("name=\"cita-001\" value=\"" + CONSULTA + "\"")),
                    () -> assertTrue(agenda.contains("name=\"cita-003\" value=\"" + PRUEBA + "\"")),
                    () -> assertFalse(agenda.contains("cita-002")));
        }

        @Test
        @DisplayName("POST con varias casillas marcadas las confirma y avisa")
        void confirmaVarias() throws IOException {
            // Ejecutar
            String html = post("idPaciente=" + PACIENTE + "&cita-001=" + CONSULTA + "&cita-003=" + PRUEBA);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Ha confirmado 2 citas.")),
                    () -> assertTrue(html.contains("Ya tiene todas sus citas pendientes confirmadas.")),
                    () -> assertFalse(html.contains("type=\"checkbox\"")));
        }

        @Test
        @DisplayName("Las casillas marcadas se leen en el orden de las filas y se ignoran los demás campos")
        void casillasMarcadas() {
            // Ejecutar
            List<String> marcadas = ConfirmacionCitasHttp.citasMarcadas(Map.of("idPaciente", PACIENTE,
                    "cita-003", "C-3", "cita-001", "C-1", "otro", "x"));
            // Comprobar
            assertEquals(List.of("C-1", "C-3"), marcadas);
        }
    }

    @Nested
    @DisplayName("CA3 - La cita confirmada se muestra con su estado actualizado")
    class EstadoActualizado {

        @Test
        @DisplayName("POST con una cita la deja confirmada con la fecha de hoy y sin casilla; la otra sigue pendiente")
        void confirmaUna() throws IOException {
            // Ejecutar
            String html = post("idPaciente=" + PACIENTE + "&cita-001=" + CONSULTA);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Ha confirmado su cita del 17/12/2026 16:45.")),
                    () -> assertTrue(html.contains("<td>17/12/2026</td><td>16:45</td><td>Consulta del médico MED-2</td>"
                            + "<td>Consulta</td><td>Confirmada el 08/12/2026 10:00</td>")),
                    () -> assertTrue(html.contains("Pendiente de confirmar (reprogramada)")),
                    () -> assertFalse(html.contains("value=\"" + CONSULTA + "\"")));
        }
    }

    @Nested
    @DisplayName("Errores")
    class Errores {

        @Test
        @DisplayName("ERR: POST sin marcar ninguna vuelve a la agenda con el error de selección")
        void sinMarcar() throws IOException {
            // Ejecutar
            String html = post("idPaciente=" + PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise la selección")),
                    () -> assertTrue(html.contains("Seleccione al menos una cita para confirmar.")),
                    () -> assertTrue(html.contains("name=\"cita-001\"")));
        }

        @Test
        @DisplayName("ERR: POST con una cita ajena da el error de permisos y no confirma ninguna")
        void citaAjena() throws IOException {
            // Ejecutar
            String html = post("idPaciente=" + PACIENTE + "&cita-001=" + CONSULTA + "&cita-002="
                    + FabricaConfirmacionCitas.CITA_DE_OTRO_PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos")),
                    () -> assertTrue(html.contains("name=\"cita-001\" value=\"" + CONSULTA + "\"")));
        }

        @Test
        @DisplayName("ERR: POST con una cita ya confirmada da el conflicto; un GET a la ruta de confirmar no confirma")
        void yaConfirmadaYGetNoConfirma() throws IOException {
            // Ejecutar
            String yaConfirmada = post("idPaciente=" + PACIENTE + "&cita-001="
                    + FabricaConfirmacionCitas.CONSULTA_CONFIRMADA);
            String getConfirmar = get(ConfirmacionCitasHttp.RUTA_CONFIRMAR + "?idPaciente=" + PACIENTE + "&cita-001="
                    + CONSULTA);
            // Comprobar
            assertAll(
                    () -> assertTrue(yaConfirmada.contains("No se ha podido confirmar")),
                    () -> assertTrue(yaConfirmada.contains("ya estaba confirmada")),
                    () -> assertFalse(getConfirmar.contains("Ha confirmado")),
                    () -> assertTrue(getConfirmar.contains("name=\"cita-001\" value=\"" + CONSULTA + "\"")));
        }

        @Test
        @DisplayName("ERR: un usuario que no es paciente ve el error de permisos y el enlace al acceso")
        void noPaciente() throws IOException {
            // Ejecutar
            String html = get(ConfirmacionCitasHttp.RUTA_CONFIRMAR_CITAS + "?idPaciente=MED-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos")),
                    () -> assertTrue(html.contains("Volver al acceso")),
                    () -> assertFalse(html.contains("<table>")));
        }
    }
}

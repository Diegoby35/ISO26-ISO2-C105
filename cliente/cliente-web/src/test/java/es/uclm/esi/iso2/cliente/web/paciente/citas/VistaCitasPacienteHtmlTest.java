package es.uclm.esi.iso2.cliente.web.paciente.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.paciente.citas.RespuestaCitasPaciente.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.citas.ResultadoCita;
import es.uclm.esi.iso2.servidor.paciente.citas.ResultadoCitasProgramadas;

/** Tests de la vista HTML del CU01: bloques, datos de cada cita, filtros y escapado de todo texto externo. */
@DisplayName("CU01 cliente - Vista de las citas del paciente")
class VistaCitasPacienteHtmlTest {

    private static final String SCRIPT = "<script>alert(1)</script>";
    private static final String SCRIPT_ESCAPADO = "&lt;script&gt;alert(1)&lt;/script&gt;";
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 10, 9, 30);

    private static ResultadoCita cita(String id, EstadoCita estado) {
        return new ResultadoCita(id, FECHA, TipoCita.PRUEBA_DIAGNOSTICA, "Ecografía abdominal", "Sala o equipo SALA-1", estado);
    }

    private static RespuestaCitasPaciente correcta(List<ResultadoCita> proximas, List<ResultadoCita> realizadas,
                                                   List<ResultadoCita> otras) {
        return RespuestaCitasPaciente.correcta(new ResultadoCitasProgramadas("PAC-3", proximas, realizadas, otras));
    }

    @Nested
    @DisplayName("CA2 y CA3 - Datos de cada cita, separados en bloques")
    class Bloques {

        @Test
        @DisplayName("CE: muestra cada bloque con su número de citas y cada cita con fecha, hora, lugar, tipo y estado")
        void conCitas() {
            // Ejecutar
            String html = VistaCitasPacienteHtml.citas("PAC-3", FiltrosCitas.vacios(), correcta(
                    List.of(cita("C-1", EstadoCita.REPROGRAMADA)), List.of(cita("C-2", EstadoCita.REALIZADA)),
                    List.of(cita("C-3", EstadoCita.CANCELADA))));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<h2>Próximas citas (1)</h2>")),
                    () -> assertTrue(html.contains("<h2>Citas realizadas (1)</h2>")),
                    () -> assertTrue(html.contains("<h2>Otras citas (canceladas o pasadas sin realizar) (1)</h2>")),
                    () -> assertTrue(html.contains("<th>Fecha</th><th>Hora</th><th>Lugar</th><th>Tipo de prueba</th><th>Estado</th>")),
                    () -> assertTrue(html.contains("<td>10/12/2026</td><td>09:30</td><td>Sala o equipo SALA-1</td>"
                            + "<td>Ecografía abdominal</td><td>Reprogramada</td>")),
                    () -> assertTrue(html.contains("<td>Realizada</td>")),
                    () -> assertTrue(html.contains("<td>Cancelada</td>")),
                    () -> assertTrue(html.contains("Paciente: <strong>PAC-3</strong>")));
        }

        @Test
        @DisplayName("CE: una cita confirmada en el CU02 lleva «Confirmada» junto al estado, y hay enlace para confirmar")
        void confirmada() {
            // Preparar
            ResultadoCita confirmada = new ResultadoCita("C-1", FECHA, TipoCita.CONSULTA, "Consulta médica",
                    "Consulta del médico MED-1", EstadoCita.PROGRAMADA, true);
            // Ejecutar
            String html = VistaCitasPacienteHtml.citas("PAC-3", FiltrosCitas.vacios(), correcta(
                    List.of(confirmada, cita("C-2", EstadoCita.PROGRAMADA)), List.of(), List.of()));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<td>Programada · Confirmada</td>")),
                    () -> assertTrue(html.contains("<td>Programada</td>")),
                    () -> assertTrue(html.contains("href=\"/confirmar-citas?idPaciente=PAC-3\">Confirmar mis próximas citas")));
        }

        @Test
        @DisplayName("CE: un bloque vacío lo dice, en lugar de una tabla vacía")
        void sinCitas() {
            // Ejecutar
            String html = VistaCitasPacienteHtml.citas("PAC-3", FiltrosCitas.vacios(), correcta(List.of(), List.of(), List.of()));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("No tiene citas próximas.")),
                    () -> assertTrue(html.contains("No tiene citas realizadas.")),
                    () -> assertTrue(html.contains("No tiene otras citas.")),
                    () -> assertFalse(html.contains("<table>")));
        }
    }

    @Nested
    @DisplayName("Acceso, filtros y errores")
    class Formularios {

        @Test
        @DisplayName("CE: el acceso pide el paciente y consulta por GET")
        void acceso() {
            // Ejecutar
            String html = VistaCitasPacienteHtml.acceso();
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<form method=\"get\" action=\"/mis-citas\">")),
                    () -> assertTrue(html.contains("<label for=\"idPaciente\">")));
        }

        @Test
        @DisplayName("CE: los filtros se envían por GET con el paciente, quedan rellenos y tienen su etiqueta")
        void filtrosRellenos() {
            // Ejecutar
            String html = VistaCitasPacienteHtml.citas("PAC-3",
                    new FiltrosCitas("2026-12-01", "2026-12-31", "CONSULTA", "PROGRAMADA"), correcta(List.of(), List.of(), List.of()));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<input type=\"hidden\" name=\"idPaciente\" value=\"PAC-3\">")),
                    () -> assertTrue(html.contains("name=\"desde\" type=\"date\" value=\"2026-12-01\"")),
                    () -> assertTrue(html.contains("name=\"hasta\" type=\"date\" value=\"2026-12-31\"")),
                    () -> assertTrue(html.contains("<option value=\"CONSULTA\" selected>Consulta</option>")),
                    () -> assertTrue(html.contains("<option value=\"PROGRAMADA\" selected>Programada</option>")),
                    () -> assertTrue(html.contains("<option value=\"\">Todos</option>")),
                    () -> assertTrue(html.contains("<label for=\"tipo\">")),
                    () -> assertTrue(html.contains("<label for=\"estado\">")),
                    () -> assertTrue(html.contains("href=\"/mis-citas?idPaciente=PAC-3\">Quitar filtros")));
        }

        @Test
        @DisplayName("ERR: un error de datos muestra el mensaje y los filtros para corregirlos")
        void errorDeDatos() {
            // Ejecutar
            String html = VistaCitasPacienteHtml.citas("PAC-3", FiltrosCitas.vacios(),
                    RespuestaCitasPaciente.error(TipoError.VALIDACION, "Fechas al revés"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise los filtros")),
                    () -> assertTrue(html.contains("name=\"desde\"")),
                    () -> assertFalse(html.contains("<h2>")));
        }

        @Test
        @DisplayName("ERR: un error de permisos no muestra los filtros y enlaza al acceso")
        void errorDePermisos() {
            // Ejecutar
            String html = VistaCitasPacienteHtml.citas("MED-1", FiltrosCitas.vacios(),
                    RespuestaCitasPaciente.error(TipoError.PERMISOS, "No es paciente"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos")),
                    () -> assertFalse(html.contains("name=\"desde\"")),
                    () -> assertTrue(html.contains("href=\"/mis-citas\">Volver al acceso")));
        }
    }

    @Nested
    @DisplayName("Escapado de texto externo")
    class Escapado {

        @Test
        @DisplayName("ERR: escapa el paciente, el lugar, el tipo de prueba, los filtros y los mensajes")
        void todoEscapado() {
            // Preparar
            ResultadoCita maliciosa = new ResultadoCita("C-1", FECHA, TipoCita.CONSULTA, SCRIPT, SCRIPT, EstadoCita.PROGRAMADA);
            // Ejecutar
            String citas = VistaCitasPacienteHtml.citas(SCRIPT, new FiltrosCitas(SCRIPT, SCRIPT, SCRIPT, SCRIPT),
                    RespuestaCitasPaciente.correcta(new ResultadoCitasProgramadas(SCRIPT, List.of(maliciosa), List.of(), List.of())));
            String errorHtml = VistaCitasPacienteHtml.citas("PAC-3", FiltrosCitas.vacios(),
                    RespuestaCitasPaciente.error(TipoError.VALIDACION, SCRIPT));
            // Comprobar
            assertAll(
                    () -> assertFalse(citas.contains(SCRIPT)),
                    () -> assertTrue(citas.contains(SCRIPT_ESCAPADO)),
                    () -> assertFalse(errorHtml.contains(SCRIPT)),
                    () -> assertTrue(errorHtml.contains(SCRIPT_ESCAPADO)));
        }

        @Test
        @DisplayName("CE: el enlace codifica el paciente")
        void enlace() {
            // Ejecutar y comprobar
            assertEquals("/mis-citas?idPaciente=PAC+3%26X", VistaCitasPacienteHtml.enlaceCitas("PAC 3&X"));
        }
    }
}

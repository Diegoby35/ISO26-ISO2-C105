package es.uclm.esi.iso2.cliente.web.paciente.cambios;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.paciente.cambios.RespuestaCambiosCitas.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.cambios.CitaCambiable;
import es.uclm.esi.iso2.servidor.paciente.cambios.EstadoSolicitudCambio;
import es.uclm.esi.iso2.servidor.paciente.cambios.FranjaHoraria;
import es.uclm.esi.iso2.servidor.paciente.cambios.PreferenciaCambio;
import es.uclm.esi.iso2.servidor.paciente.cambios.ResultadoAgendaCambios;
import es.uclm.esi.iso2.servidor.paciente.cambios.ResultadoSolicitudCambio;

/** Tests del HTML del CU03 con resultados construidos a mano. */
@DisplayName("CU03 cliente - Vista de la solicitud de cambio de citas")
class VistaCambiosCitasHtmlTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 17, 17, 30);
    private static final String SCRIPT = "<script>alert(1)</script>";

    private static CitaCambiable cita(String id, boolean pendiente) {
        return new CitaCambiable(id, FECHA, TipoCita.PRUEBA_DIAGNOSTICA, "Sala o equipo SALA-1", EstadoCita.PROGRAMADA,
                pendiente);
    }

    private static ResultadoSolicitudCambio solicitud(String motivo, EstadoSolicitudCambio estado) {
        return new ResultadoSolicitudCambio("CAMB-1", "C-1", FECHA, motivo,
                List.of(new PreferenciaCambio(LocalDate.of(2026, 12, 20), FranjaHoraria.MANANA)),
                LocalDateTime.of(2026, 12, 9, 10, 0), estado, null);
    }

    private static String agenda(List<CitaCambiable> citas, List<ResultadoSolicitudCambio> solicitudes,
                                 FormularioCambio formulario) {
        return VistaCambiosCitasHtml.agenda("PAC-3", RespuestaCambiosCitas.conAgenda(
                new ResultadoAgendaCambios("PAC-3", citas, solicitudes)), formulario, null, null);
    }

    @Nested
    @DisplayName("CA1 - Elegir la cita")
    class ElegirCita {

        @Test
        @DisplayName("CE: cada cita cambiable lleva su enlace; la que ya tiene solicitud lo indica")
        void enlaces() {
            // Ejecutar
            String html = agenda(List.of(cita("C-1", false), cita("C-2", true)), List.of(), null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<td>17/12/2026 17:30</td><td>Prueba diagnóstica</td>"
                            + "<td>Sala o equipo SALA-1</td><td><a href=\"/cambiar-citas?idPaciente=PAC-3&amp;idCita=C-1\">"
                            + "Pedir cambio</a></td>")),
                    () -> assertTrue(html.contains("<td>Solicitud pendiente</td>")),
                    () -> assertTrue(html.contains("No ha pedido ningún cambio.")),
                    () -> assertFalse(html.contains("<form method=\"post\"")));
        }

        @Test
        @DisplayName("VL: sin citas pendientes lo dice en lugar de una tabla vacía")
        void sinCitas() {
            // Ejecutar
            String html = agenda(List.of(), List.of(), null);
            // Comprobar
            assertTrue(html.contains("No tiene citas pendientes."));
        }
    }

    @Nested
    @DisplayName("CA2 - Indicar las opciones preferidas")
    class Formulario {

        @Test
        @DisplayName("CE: el formulario de la cita elegida tiene motivo y tres opciones (día y franja) con lo escrito")
        void formulario() {
            // Preparar
            FormularioCambio escrito = new FormularioCambio("C-1", "Viaje", List.of("2026-12-20"), List.of("TARDE"));
            // Ejecutar
            String html = agenda(List.of(cita("C-1", false)), List.of(), escrito);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<h2>Pedir el cambio de la cita del 17/12/2026 17:30</h2>")),
                    () -> assertTrue(html.contains("<p>Prueba diagnóstica en Sala o equipo SALA-1.</p>")),
                    () -> assertTrue(html.contains("<form method=\"post\" action=\"/cambiar-citas/solicitar\">")),
                    () -> assertTrue(html.contains("name=\"motivo\" type=\"text\" value=\"Viaje\"")),
                    () -> assertTrue(html.contains("id=\"fecha1\" name=\"fecha1\" type=\"date\" value=\"2026-12-20\"")),
                    () -> assertTrue(html.contains("id=\"fecha3\" name=\"fecha3\" type=\"date\" value=\"\"")),
                    () -> assertTrue(html.contains("<option value=\"TARDE\" selected>Tarde</option>")),
                    () -> assertTrue(html.contains("<option value=\"INDIFERENTE\">Cualquier hora</option>")),
                    () -> assertTrue(html.contains("<legend>Opción 3</legend>")),
                    () -> assertTrue(html.contains("No pedir el cambio")));
        }

        @Test
        @DisplayName("ERR: si la cita elegida no está o ya tiene solicitud, no hay formulario")
        void citaNoDisponible() {
            // Ejecutar
            String otra = agenda(List.of(cita("C-1", false)), List.of(), FormularioCambio.vacio("C-9"));
            String pendiente = agenda(List.of(cita("C-1", true)), List.of(), FormularioCambio.vacio("C-1"));
            // Comprobar
            assertAll(
                    () -> assertTrue(otra.contains("no está entre las que puede cambiar ahora")),
                    () -> assertFalse(otra.contains("name=\"motivo\"")),
                    () -> assertFalse(pendiente.contains("name=\"motivo\"")));
        }
    }

    @Nested
    @DisplayName("CA3 - Estado de las solicitudes")
    class Solicitudes {

        @Test
        @DisplayName("CE: cada solicitud sale con la cita, la fecha en que se pidió, el motivo, las opciones y el estado")
        void tabla() {
            // Ejecutar
            String html = agenda(List.of(), List.of(solicitud("Viaje", EstadoSolicitudCambio.PENDIENTE),
                    solicitud("Otra", EstadoSolicitudCambio.RECHAZADA)), null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Mis solicitudes de cambio (2)")),
                    () -> assertTrue(html.contains("<td>17/12/2026 17:30</td><td>09/12/2026 10:00</td><td>Viaje</td>"
                            + "<td>20/12/2026 (Mañana)</td><td>Pendiente de revisar</td>")),
                    () -> assertTrue(html.contains("<td>Rechazada</td>")));
        }

        @Test
        @DisplayName("CE: el aviso tras registrar se muestra; uno vacío, no")
        void aviso() {
            // Preparar
            RespuestaCambiosCitas respuesta = RespuestaCambiosCitas.conAgenda(
                    new ResultadoAgendaCambios("PAC-3", List.of(), List.of()));
            // Ejecutar
            String conAviso = VistaCambiosCitasHtml.agenda("PAC-3", respuesta, null, "Registrada", null);
            String sinAviso = VistaCambiosCitasHtml.agenda("PAC-3", respuesta, null, " ", respuesta);
            // Comprobar
            assertAll(
                    () -> assertTrue(conAviso.contains("<p class=\"aviso\" role=\"status\">Registrada</p>")),
                    () -> assertFalse(sinAviso.contains("class=\"aviso\"")),
                    () -> assertFalse(sinAviso.contains("class=\"error\"")));
        }
    }

    @Nested
    @DisplayName("Errores y seguridad")
    class Errores {

        @Test
        @DisplayName("ERR: sin permisos solo muestra el error y el enlace al acceso; otro error, el acceso")
        void erroresAlConsultar() {
            // Ejecutar
            String permisos = VistaCambiosCitasHtml.agenda("MED-1",
                    RespuestaCambiosCitas.error(TipoError.PERMISOS, "No es paciente"), null, null, null);
            String otro = VistaCambiosCitasHtml.agenda("PAC-3",
                    RespuestaCambiosCitas.error(TipoError.VALIDACION, "Raro"), null, null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(permisos.contains("Volver al acceso")),
                    () -> assertFalse(permisos.contains("name=\"idPaciente\"")),
                    () -> assertTrue(otro.contains("Revise los datos")),
                    () -> assertTrue(otro.contains("name=\"idPaciente\"")));
        }

        @Test
        @DisplayName("ERR: el error al registrar sale encima, con su título")
        void errorAlRegistrar() {
            // Ejecutar
            String html = VistaCambiosCitasHtml.agenda("PAC-3", RespuestaCambiosCitas.conAgenda(
                            new ResultadoAgendaCambios("PAC-3", List.of(cita("C-1", false)), List.of())),
                    FormularioCambio.vacio("C-1"), null, RespuestaCambiosCitas.error(TipoError.CONFLICTO, "Ya pedida"));
            // Comprobar
            assertTrue(html.contains("<strong>No se puede pedir el cambio:</strong> Ya pedida"));
        }

        @Test
        @DisplayName("ERR: los datos externos se escapan (lugar, motivo, paciente e identificador en el enlace)")
        void escapa() {
            // Preparar
            CitaCambiable maliciosa = new CitaCambiable(SCRIPT, FECHA, TipoCita.CONSULTA, SCRIPT, EstadoCita.PROGRAMADA,
                    false);
            // Ejecutar
            String html = VistaCambiosCitasHtml.agenda(SCRIPT, RespuestaCambiosCitas.conAgenda(
                            new ResultadoAgendaCambios(SCRIPT, List.of(maliciosa),
                                    List.of(solicitud(SCRIPT, EstadoSolicitudCambio.PENDIENTE)))),
                    new FormularioCambio(SCRIPT, SCRIPT, List.of(), List.of()), null, null);
            // Comprobar
            assertAll(
                    () -> assertFalse(html.contains(SCRIPT)),
                    () -> assertTrue(html.contains("&lt;script&gt;")),
                    () -> assertEquals("/cambiar-citas?idPaciente=PAC+3", VistaCambiosCitasHtml.enlaceCambiarCitas("PAC 3")));
        }
    }
}

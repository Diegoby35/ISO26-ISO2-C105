package es.uclm.esi.iso2.cliente.web.paciente.cambios;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.cambios.FabricaSolicitudCambioCitas;
import es.uclm.esi.iso2.servidor.paciente.cambios.SolicitudCambioRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/**
 * Tests de la atención de peticiones HTTP del CU03, con el {@code HttpExchange} falso común y el servicio real de
 * la fábrica con una fecha fija (9/12/2026 10:00). La consulta de ejemplo es del 17/12 a las 17:30 y la prueba del
 * 22/12 a las 18:15 ya tiene una solicitud pendiente.
 */
@DisplayName("CU03 cliente - Atención de peticiones HTTP de la solicitud de cambio de citas")
class CambiosCitasHttpTest {

    private static final String PACIENTE = FabricaSolicitudCambioCitas.PACIENTE_EJEMPLO;
    private static final String CONSULTA = FabricaSolicitudCambioCitas.CONSULTA_CAMBIABLE;
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 9).atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final CambiosCitasControlador controlador = new CambiosCitasControlador(
            FabricaSolicitudCambioCitas.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                    new SolicitudCambioRepositoryEnMemoria(), FabricaHistorialPruebas.registroPacientesDeEjemplo(),
                    RELOJ));

    private String atender(IntercambioFalso intercambio) throws IOException {
        CambiosCitasHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    private String get(String uri) throws IOException {
        return atender(IntercambioFalso.get(uri));
    }

    private String post(String cuerpo) throws IOException {
        return atender(IntercambioFalso.post(CambiosCitasHttp.RUTA_SOLICITAR, cuerpo));
    }

    @Nested
    @DisplayName("CA1 - Elegir la cita")
    class ElegirCita {

        @Test
        @DisplayName("GET sin paciente muestra el acceso; con paciente, su agenda con un enlace por cita cambiable")
        void accesoYAgenda() throws IOException {
            // Ejecutar
            String acceso = get(CambiosCitasHttp.RUTA_CAMBIAR_CITAS);
            String agenda = get(VistaCambiosCitasHtml.enlaceCambiarCitas(PACIENTE));
            // Comprobar
            assertAll(
                    () -> assertTrue(acceso.contains("Ver mis citas")),
                    () -> assertTrue(agenda.contains("Mis citas pendientes (2)")),
                    () -> assertTrue(agenda.contains("href=\"/cambiar-citas?idPaciente=PAC-3&amp;idCita=" + CONSULTA
                            + "\">Pedir cambio</a>")),
                    () -> assertTrue(agenda.contains("<td>Solicitud pendiente</td>")),
                    () -> assertFalse(agenda.contains("name=\"motivo\"")));
        }

        @Test
        @DisplayName("GET con una cita muestra su formulario; con una que no puede cambiar, lo dice")
        void formulario() throws IOException {
            // Ejecutar
            String conCita = get(VistaCambiosCitasHtml.enlacePedirCambio(PACIENTE, CONSULTA));
            String conPendiente = get(VistaCambiosCitasHtml.enlacePedirCambio(PACIENTE,
                    FabricaSolicitudCambioCitas.PRUEBA_CON_SOLICITUD));
            // Comprobar
            assertAll(
                    () -> assertTrue(conCita.contains("Pedir el cambio de la cita del 17/12/2026 17:30")),
                    () -> assertTrue(conCita.contains("<input type=\"hidden\" name=\"idCita\" value=\"" + CONSULTA + "\">")),
                    () -> assertTrue(conPendiente.contains("no está entre las que puede cambiar ahora")),
                    () -> assertFalse(conPendiente.contains("name=\"motivo\"")));
        }
    }

    @Nested
    @DisplayName("CA2 y CA3 - Enviar las opciones y ver la solicitud registrada")
    class Enviar {

        @Test
        @DisplayName("POST registra la solicitud, avisa y la muestra pendiente con sus opciones; la cita ya no admite otra")
        void registra() throws IOException {
            // Ejecutar
            String html = post("idPaciente=" + PACIENTE + "&idCita=" + CONSULTA + "&motivo=Viaje+de+trabajo"
                    + "&fecha1=2026-12-20&franja1=MANANA&fecha2=2026-12-21&franja2=TARDE&fecha3=&franja3=");
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Su solicitud de cambio ha quedado registrada")),
                    () -> assertTrue(html.contains("Mis solicitudes de cambio (2)")),
                    () -> assertTrue(html.contains("<td>Viaje de trabajo</td><td>20/12/2026 (Mañana); "
                            + "21/12/2026 (Tarde)</td><td>Pendiente de revisar</td>")),
                    () -> assertFalse(html.contains("Pedir cambio</a>")));
        }
    }

    @Nested
    @DisplayName("Errores")
    class Errores {

        @Test
        @DisplayName("ERR: POST sin opciones vuelve al formulario con el error y lo que había escrito")
        void sinOpciones() throws IOException {
            // Ejecutar
            String html = post("idPaciente=" + PACIENTE + "&idCita=" + CONSULTA + "&motivo=Viaje&fecha2=&franja2=TARDE");
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise los datos")),
                    () -> assertTrue(html.contains("Cada opción preferida necesita un día y una franja.")),
                    () -> assertTrue(html.contains("name=\"motivo\" type=\"text\" value=\"Viaje\"")),
                    () -> assertTrue(html.contains("<option value=\"TARDE\" selected>")));
        }

        @Test
        @DisplayName("ERR: POST de una cita ajena da el error de permisos; de una con solicitud pendiente, el conflicto")
        void ajenaYPendiente() throws IOException {
            // Ejecutar
            String ajena = post("idPaciente=" + PACIENTE + "&idCita=" + FabricaSolicitudCambioCitas.CITA_DE_OTRO_PACIENTE
                    + "&motivo=M&fecha1=2026-12-20&franja1=MANANA");
            String pendiente = post("idPaciente=" + PACIENTE + "&idCita=" + FabricaSolicitudCambioCitas.PRUEBA_CON_SOLICITUD
                    + "&motivo=M&fecha1=2026-12-20&franja1=MANANA");
            // Comprobar
            assertAll(
                    () -> assertTrue(ajena.contains("Sin permisos")),
                    () -> assertTrue(ajena.contains("Mis citas pendientes")),
                    () -> assertTrue(pendiente.contains("No se puede pedir el cambio")),
                    () -> assertTrue(pendiente.contains("pendiente de revisar")));
        }

        @Test
        @DisplayName("ERR: un GET a la ruta de solicitar no registra nada; quien no es paciente ve el error de permisos")
        void getNoRegistraYNoPaciente() throws IOException {
            // Ejecutar
            String getSolicitar = get(CambiosCitasHttp.RUTA_SOLICITAR + "?idPaciente=" + PACIENTE + "&idCita=" + CONSULTA
                    + "&motivo=M&fecha1=2026-12-20&franja1=MANANA");
            String noPaciente = get(CambiosCitasHttp.RUTA_CAMBIAR_CITAS + "?idPaciente=MED-1");
            // Comprobar
            assertAll(
                    () -> assertFalse(getSolicitar.contains("ha quedado registrada")),
                    () -> assertTrue(getSolicitar.contains("Mis solicitudes de cambio (1)")),
                    () -> assertTrue(noPaciente.contains("Sin permisos")),
                    () -> assertTrue(noPaciente.contains("Volver al acceso")));
        }
    }
}

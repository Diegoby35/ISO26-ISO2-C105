package es.uclm.esi.iso2.cliente.web.paciente.cancelaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.FabricaCancelacionCitasPaciente;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

@DisplayName("CU04 cliente - Atención de peticiones HTTP de la cancelación de citas por el paciente")
class CancelacionesPacienteHttpTest {

    private static final String PACIENTE = FabricaCancelacionCitasPaciente.PACIENTE_EJEMPLO;
    private static final String CITA = FabricaCancelacionCitasPaciente.CITA_CONSULTA;

    private final CancelacionesPacienteControlador controlador = new CancelacionesPacienteControlador(
            FabricaCancelacionCitasPaciente.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                    new CancelacionRepositoryEnMemoria(), FabricaHistorialPruebas.registroPacientesDeEjemplo(),
                    Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneId.of("Europe/Madrid"))));

    private String atender(IntercambioFalso intercambio) throws IOException {
        CancelacionesPacienteHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    private String get(String uri) throws IOException {
        return atender(IntercambioFalso.get(uri));
    }

    private String post(String cuerpo) throws IOException {
        return atender(IntercambioFalso.post(CancelacionesPacienteHttp.RUTA_SOLICITAR, cuerpo));
    }

    @Test
    @DisplayName("GET sin paciente muestra el acceso; con paciente, su agenda")
    void accesoYAgenda() throws IOException {
        // Ejecutar
        String acceso = get(CancelacionesPacienteHttp.RUTA_CANCELAR_CITAS);
        String agenda = get(CancelacionesPacienteHttp.RUTA_CANCELAR_CITAS + "?idPaciente=" + PACIENTE);
        String noPaciente = get(CancelacionesPacienteHttp.RUTA_CANCELAR_CITAS + "?idPaciente=ADMVO-1");
        // Comprobar
        assertAll(
                () -> assertTrue(acceso.contains("Ver mis citas")),
                () -> assertTrue(agenda.contains("name=\"idCita\" value=\"" + CITA + "\"")),
                () -> assertTrue(agenda.contains("El centro")),
                () -> assertTrue(noPaciente.contains("Sin permisos")));
    }

    @Test
    @DisplayName("POST cancela la cita, avisa y la cita pasa de pendientes a canceladas")
    void cancela() throws IOException {
        // Ejecutar
        String html = post("idPaciente=" + PACIENTE + "&idCita=" + CITA + "&motivo=Viaje");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Su cita ha quedado cancelada")),
                () -> assertFalse(html.contains("name=\"idCita\" value=\"" + CITA + "\"")),
                () -> assertTrue(html.contains("<td>Usted</td><td>Viaje</td>")));
    }

    @Test
    @DisplayName("POST sin motivo vuelve a la agenda con el error; un GET a la ruta de cancelar no cancela")
    void erroresYGetNoCancela() throws IOException {
        // Ejecutar
        String sinMotivo = post("idPaciente=" + PACIENTE + "&idCita=" + CITA + "&motivo=");
        String ajena = post("idPaciente=" + PACIENTE + "&idCita=" + FabricaCancelacionCitasPaciente.CITA_DE_OTRO_PACIENTE
                + "&motivo=M");
        String porGet = get(CancelacionesPacienteHttp.RUTA_SOLICITAR + "?idPaciente=" + PACIENTE + "&idCita=" + CITA
                + "&motivo=Viaje");
        String sinPaciente = post("idCita=" + CITA + "&motivo=Viaje");
        // Comprobar
        assertAll(
                () -> assertTrue(sinMotivo.contains("Revise los datos")),
                () -> assertTrue(ajena.contains("Sin permisos")),
                () -> assertTrue(porGet.contains("name=\"idCita\" value=\"" + CITA + "\"")),
                () -> assertFalse(porGet.contains("Su cita ha quedado cancelada")),
                () -> assertTrue(sinPaciente.contains("Ver mis citas")));
    }
}

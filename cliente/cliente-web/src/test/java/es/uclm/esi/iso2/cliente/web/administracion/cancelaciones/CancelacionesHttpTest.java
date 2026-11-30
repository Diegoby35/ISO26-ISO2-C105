package es.uclm.esi.iso2.cliente.web.administracion.cancelaciones;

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
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.FabricaCancelacionCitas;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;

@DisplayName("CU26 cliente - Atención de peticiones HTTP de cancelación de citas")
class CancelacionesHttpTest {

    private static final String ADMIN = FabricaCancelacionCitas.ADMINISTRATIVO_EJEMPLO;
    private static final String PACIENTE = FabricaCancelacionCitas.PACIENTE_EJEMPLO;
    private static final String CITA = FabricaCancelacionCitas.CITA_CONSULTA;

    private final CancelacionesControlador controlador = new CancelacionesControlador(
            FabricaCancelacionCitas.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                    new CancelacionRepositoryEnMemoria(),
                    Clock.fixed(Instant.parse("2026-11-30T09:00:00Z"), ZoneId.of("Europe/Madrid"))));

    private String get(String uri) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.get(uri);
        CancelacionesHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    private String post(String cuerpo) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.post(CancelacionesHttp.RUTA_CANCELAR, cuerpo);
        CancelacionesHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin administrativo o sin paciente muestra el acceso; con los dos, las citas del paciente")
    void getAccesoYCitas() throws IOException {
        // Ejecutar
        String sinNada = get(CancelacionesHttp.RUTA_CANCELACIONES);
        String sinPaciente = get(CancelacionesHttp.RUTA_CANCELACIONES + "?idAdministrativo=" + ADMIN);
        String conTodo = get(CancelacionesHttp.RUTA_CANCELACIONES + "?idAdministrativo=" + ADMIN + "&idPaciente=" + PACIENTE);
        String sinPermiso = get(CancelacionesHttp.RUTA_CANCELACIONES + "?idAdministrativo=MED-1&idPaciente=" + PACIENTE);
        // Comprobar
        assertAll(
                () -> assertTrue(sinNada.contains("Ver citas del paciente")),
                () -> assertTrue(sinPaciente.contains("value=\"" + ADMIN + "\"")),
                () -> assertTrue(conTodo.contains(CITA)),
                () -> assertTrue(conTodo.contains(FabricaCancelacionCitas.CITA_PRUEBA)),
                () -> assertFalse(conTodo.contains(FabricaCancelacionCitas.CITA_REALIZADA)),
                () -> assertTrue(sinPermiso.contains("Sin permisos")));
    }

    @Test
    @DisplayName("POST cancelar cancela la cita, la quita de las cancelables y la muestra en el historial")
    void postCancela() throws IOException {
        // Ejecutar
        String html = post("idAdministrativo=" + ADMIN + "&idPaciente=" + PACIENTE + "&idCita=" + CITA
                + "&motivo=El+paciente+no+puede+acudir");
        String despues = get(CancelacionesHttp.RUTA_CANCELACIONES + "?idAdministrativo=" + ADMIN + "&idPaciente=" + PACIENTE);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Cita " + CITA + " cancelada")),
                () -> assertTrue(html.contains("El paciente no puede acudir")),
                () -> assertFalse(despues.contains("name=\"idCita\" value=\"" + CITA + "\"")),
                () -> assertTrue(despues.contains("<td>" + CITA + "</td>")));
    }

    @Test
    @DisplayName("POST con error vuelve a las citas con el error y el motivo escrito; sin paciente vuelve al acceso")
    void postConError() throws IOException {
        // Ejecutar
        String sinMotivo = post("idAdministrativo=" + ADMIN + "&idPaciente=" + PACIENTE + "&idCita=" + CITA + "&motivo=");
        String realizada = post("idAdministrativo=" + ADMIN + "&idPaciente=" + PACIENTE + "&idCita="
                + FabricaCancelacionCitas.CITA_REALIZADA + "&motivo=Escrito");
        String sinPaciente = post("idAdministrativo=" + ADMIN + "&idCita=CITA-NO-EXISTE&motivo=M");
        String sinPacienteOk = post("idAdministrativo=" + ADMIN + "&idCita=" + FabricaCancelacionCitas.CITA_PRUEBA + "&motivo=M");
        // Comprobar
        assertAll(
                () -> assertTrue(sinMotivo.contains("Revise los datos")),
                () -> assertTrue(sinMotivo.contains("name=\"idCita\" value=\"" + CITA + "\"")),
                () -> assertTrue(realizada.contains("No se puede realizar la operación")),
                () -> assertTrue(sinPaciente.contains("Ver citas del paciente")),
                () -> assertTrue(sinPacienteOk.contains("Cita " + FabricaCancelacionCitas.CITA_PRUEBA + " cancelada")));
    }

    @Test
    @DisplayName("GET a la ruta de cancelar no cancela nada: muestra el acceso")
    void getCancelarNoCancela() throws IOException {
        // Ejecutar
        String html = get(CancelacionesHttp.RUTA_CANCELAR + "?idAdministrativo=" + ADMIN + "&idCita=" + CITA + "&motivo=M");
        String citas = get(CancelacionesHttp.RUTA_CANCELACIONES + "?idAdministrativo=" + ADMIN + "&idPaciente=" + PACIENTE);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Ver citas del paciente")),
                () -> assertTrue(citas.contains("name=\"idCita\" value=\"" + CITA + "\"")));
    }
}

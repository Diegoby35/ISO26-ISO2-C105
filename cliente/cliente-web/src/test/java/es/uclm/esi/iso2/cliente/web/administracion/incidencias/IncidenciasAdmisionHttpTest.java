package es.uclm.esi.iso2.cliente.web.administracion.incidencias;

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
import es.uclm.esi.iso2.servidor.administracion.incidencias.FabricaGestionIncidenciasPaciente;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.incidencias.FabricaComunicacionIncidencias;

/**
 * Tests de la atención de peticiones HTTP del CU08 (Admisión), con el {@code HttpExchange} falso común y el servicio
 * real de la fábrica con una fecha fija (11/12/2026 10:00): hay una incidencia abierta y otra cerrada de PAC-3.
 */
@DisplayName("CU08 cliente - Atención de peticiones HTTP de la gestión de incidencias (Admisión)")
class IncidenciasAdmisionHttpTest {

    private static final String ADMINISTRATIVO = FabricaGestionIncidenciasPaciente.ADMINISTRATIVO_EJEMPLO;
    private static final String ABIERTA = FabricaComunicacionIncidencias.INCIDENCIA_ABIERTA;
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 11).atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final IncidenciasAdmisionControlador controlador = new IncidenciasAdmisionControlador(
            FabricaGestionIncidenciasPaciente.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                    new IncidenciaPacienteRepositoryEnMemoria(), RELOJ));

    private IntercambioFalso atender(IntercambioFalso intercambio) throws IOException {
        IncidenciasAdmisionHttp.atender(intercambio, controlador);
        return intercambio;
    }

    private String get(String uri) throws IOException {
        IntercambioFalso intercambio = atender(IntercambioFalso.get(uri));
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    private IntercambioFalso post(String cuerpo) throws IOException {
        return atender(IntercambioFalso.post(IncidenciasAdmisionHttp.RUTA_CERRAR, cuerpo));
    }

    @Test
    @DisplayName("GET sin administrativo muestra el acceso; con él, las abiertas con su formulario y las cerradas")
    void bandeja() throws IOException {
        // Ejecutar
        String acceso = get(IncidenciasAdmisionHttp.RUTA_INCIDENCIAS_ADMISION);
        String html = get(IncidenciasAdmisionHttp.RUTA_INCIDENCIAS_ADMISION + "?idAdministrativo=" + ADMINISTRATIVO);
        // Comprobar
        assertAll(
                () -> assertTrue(acceso.contains("name=\"idAdministrativo\"")),
                () -> assertFalse(acceso.contains("Incidencias abiertas")),
                () -> assertTrue(html.contains("Incidencias abiertas (1)")),
                () -> assertTrue(html.contains("Incidencias cerradas (1)")),
                () -> assertTrue(html.contains("name=\"idIncidencia\" value=\"" + ABIERTA + "\"")),
                () -> assertTrue(html.contains("Me atendieron 50 minutos tarde")));
    }

    @Test
    @DisplayName("POST correcto cierra la incidencia y redirige (303) a la bandeja con el aviso")
    void cierra() throws IOException {
        // Ejecutar
        IntercambioFalso respuesta = post("idAdministrativo=" + ADMINISTRATIVO + "&idIncidencia=" + ABIERTA
                + "&respuesta=Lo+sentimos");
        String destino = respuesta.getResponseHeaders().getFirst("Location");
        String html = get(destino);
        // Comprobar
        assertAll(
                () -> assertEquals(303, respuesta.getResponseCode()),
                () -> assertEquals(IncidenciasAdmisionHttp.RUTA_INCIDENCIAS_ADMISION + "?idAdministrativo=ADMVO-1"
                        + "&cerrada=si", destino),
                () -> assertTrue(html.contains(IncidenciasAdmisionHttp.AVISO_CERRADA)),
                () -> assertTrue(html.contains("Incidencias abiertas (0)")),
                () -> assertTrue(html.contains("No hay incidencias abiertas.")),
                () -> assertTrue(html.contains("<td>Lo sentimos</td>")));
    }

    @Test
    @DisplayName("ERR: sin respuesta vuelve a la bandeja con el error; cerrar dos veces da el error de estado")
    void errores() throws IOException {
        // Ejecutar
        IntercambioFalso sinRespuesta = post("idAdministrativo=" + ADMINISTRATIVO + "&idIncidencia=" + ABIERTA
                + "&respuesta=+");
        post("idAdministrativo=" + ADMINISTRATIVO + "&idIncidencia=" + ABIERTA + "&respuesta=R");
        IntercambioFalso otraVez = post("idAdministrativo=" + ADMINISTRATIVO + "&idIncidencia=" + ABIERTA
                + "&respuesta=R2");
        // Comprobar
        assertAll(
                () -> assertEquals(200, sinRespuesta.getResponseCode()),
                () -> assertTrue(sinRespuesta.html().contains("Escriba la respuesta para el paciente.")),
                () -> assertTrue(sinRespuesta.html().contains("Incidencias abiertas (1)")),
                () -> assertTrue(otraVez.html().contains("No se puede realizar la operación:</strong> La incidencia ya está cerrada.")));
    }

    @Test
    @DisplayName("ERR: quien no es de Admisión ve el error de permisos; un GET a cerrar no cierra nada")
    void permisosYGet() throws IOException {
        // Ejecutar
        String sinPermisos = get(IncidenciasAdmisionHttp.RUTA_INCIDENCIAS_ADMISION + "?idAdministrativo=PAC-3");
        String getCerrar = get(IncidenciasAdmisionHttp.RUTA_CERRAR + "?idAdministrativo=" + ADMINISTRATIVO
                + "&idIncidencia=" + ABIERTA + "&respuesta=R");
        IntercambioFalso postSinUsuario = post("idIncidencia=" + ABIERTA + "&respuesta=R");
        // Comprobar
        assertAll(
                () -> assertTrue(sinPermisos.contains("Sin permisos")),
                () -> assertTrue(getCerrar.contains("Incidencias abiertas (1)")),
                () -> assertTrue(postSinUsuario.html().contains("name=\"idAdministrativo\"")),
                () -> assertTrue(get(IncidenciasAdmisionHttp.RUTA_INCIDENCIAS_ADMISION + "?idAdministrativo="
                        + ADMINISTRATIVO).contains("Incidencias abiertas (1)")));
    }
}

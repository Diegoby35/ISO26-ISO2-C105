package es.uclm.esi.iso2.cliente.web.administrador.integraciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administrador.integraciones.EstadoIntegracion;
import es.uclm.esi.iso2.servidor.administrador.integraciones.ResultadoIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.AlertaIntegracion;
import es.uclm.esi.iso2.servidor.integracion.ConexionSistema;
import es.uclm.esi.iso2.servidor.integracion.EstadoConexion;
import es.uclm.esi.iso2.servidor.integracion.EstandarIntercambio;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;

@DisplayName("CU36 cliente - Vista de las integraciones")
class VistaIntegracionesHtmlTest {

    private static final ConexionSistema HCE = new ConexionSistema(SistemaHospitalario.HCE,
            "https://hce.hospital.es/fhir?a=1&b=<2>", EstandarIntercambio.FHIR, true, 10);

    private static RespuestaIntegraciones situacion(EstadoConexion estadoHce, List<AlertaIntegracion> alertas,
                                                    String aviso) {
        return RespuestaIntegraciones.correcta(new ResultadoIntegraciones(List.of(
                new EstadoIntegracion(SistemaHospitalario.SSO, null, EstadoConexion.SIN_CONFIGURAR),
                new EstadoIntegracion(SistemaHospitalario.HCE, HCE, estadoHce)), alertas, aviso));
    }

    @Test
    @DisplayName("Tabla de sistemas: sin conexión salen guiones y «Configurar»; con conexión, sus datos escapados")
    void tablaDeSistemas() {
        // Ejecutar
        String html = VistaIntegracionesHtml.panel("ADMIN-1", situacion(EstadoConexion.CONECTADA, List.of(), null),
                null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<td>Inicio de sesión único (SSO)</td><td>-</td><td>-</td><td>-</td>"
                        + "<td>Sin configurar</td>")),
                () -> assertTrue(html.contains("&amp;sistema=SSO\">Configurar</a>")),
                () -> assertTrue(html.contains("<td>https://hce.hospital.es/fhir?a=1&amp;b=&lt;2&gt;</td>")),
                () -> assertTrue(html.contains("<td>HL7 FHIR (recursos clínicos por API REST)</td><td>10 s</td>"
                        + "<td>Conectada</td>")),
                () -> assertTrue(html.contains("&amp;sistema=HCE\">Modificar</a>")),
                () -> assertTrue(html.contains("action=\"/integraciones/comprobar\"")),
                () -> assertFalse(html.contains("role=\"alert\"")));
    }

    @Test
    @DisplayName("CA3: con un sistema sin conexión se muestra el aviso destacado y la tabla de alertas")
    void avisoYAlertas() {
        // Preparar
        AlertaIntegracion alerta = new AlertaIntegracion("ALR-1", LocalDateTime.of(2026, 12, 10, 9, 5),
                SistemaHospitalario.HCE, "No se puede conectar con <HCE>");
        // Ejecutar
        String html = VistaIntegracionesHtml.panel("ADMIN-1",
                situacion(EstadoConexion.SIN_CONEXION, List.of(alerta), "Comprobadas 1 conexiones."), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("role=\"alert\"><strong>Sin conexión con los servicios del hospital:"
                        + "</strong> No responde: Historia Clínica Electrónica (HCE).")),
                () -> assertTrue(html.contains("Comprobadas 1 conexiones.")),
                () -> assertTrue(html.contains("<td>10/12/2026 09:05</td><td>Historia Clínica Electrónica (HCE)</td>"
                        + "<td>No se puede conectar con &lt;HCE&gt;</td>")));
    }

    @Test
    @DisplayName("Formulario: los cuatro sistemas, los cinco estándares, lo escrito y la casilla de activa")
    void formulario() {
        // Ejecutar
        String vacio = VistaIntegracionesHtml.panel("ADMIN-1", situacion(EstadoConexion.SIN_COMPROBAR, List.of(), null),
                null, null);
        String relleno = VistaIntegracionesHtml.panel("ADMIN-1", situacion(EstadoConexion.SIN_COMPROBAR, List.of(), null),
                null, new FormularioConexion("RIS_PACS", "https://\"pacs\"", "DICOM", null, "61"));
        // Comprobar
        assertAll(
                () -> assertEquals(SistemaHospitalario.values().length + EstandarIntercambio.values().length + 2,
                        vacio.split("<option").length - 1),
                () -> assertTrue(vacio.contains("name=\"activa\" type=\"checkbox\" value=\"si\" style=\"width:auto\" checked")),
                () -> assertTrue(vacio.contains("value=\"10\"")),
                () -> assertTrue(vacio.contains("RIS/PACS → DICOM o HL7")),
                () -> assertTrue(relleno.contains("<option value=\"RIS_PACS\" selected>")),
                () -> assertTrue(relleno.contains("<option value=\"DICOM\" selected>")),
                () -> assertTrue(relleno.contains("value=\"https://&quot;pacs&quot;\"")),
                () -> assertTrue(relleno.contains("value=\"61\"")),
                () -> assertFalse(relleno.contains("style=\"width:auto\" checked")));
    }

    @Test
    @DisplayName("Un error de la acción se muestra en lugar del aviso; uno de permisos oculta el panel")
    void errores() {
        // Ejecutar
        String accion = VistaIntegracionesHtml.panel("ADMIN-1", situacion(EstadoConexion.SIN_COMPROBAR, List.of(), "aviso"),
                RespuestaIntegraciones.error(RespuestaIntegraciones.TipoError.VALIDACION, "Dato <mal>"), null);
        String permisos = VistaIntegracionesHtml.panel("MED-1",
                RespuestaIntegraciones.error(RespuestaIntegraciones.TipoError.PERMISOS, "No"), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(accion.contains("<strong>Revise los datos:</strong> Dato &lt;mal&gt;")),
                () -> assertFalse(accion.contains(">aviso<")),
                () -> assertTrue(permisos.contains("<strong>Sin permisos:</strong> No")),
                () -> assertTrue(permisos.contains("Volver al acceso")),
                () -> assertFalse(permisos.contains("<table>")));
    }

    @Test
    @DisplayName("Acceso y enlace del menú, con el administrador codificado")
    void accesoYEnlace() {
        assertAll(
                () -> assertTrue(VistaIntegracionesHtml.acceso("ADMIN-1").contains("value=\"ADMIN-1\"")),
                () -> assertEquals("/integraciones?idAdministrador=ADMIN+1",
                        VistaIntegracionesHtml.enlaceIntegraciones("ADMIN 1")));
    }
}

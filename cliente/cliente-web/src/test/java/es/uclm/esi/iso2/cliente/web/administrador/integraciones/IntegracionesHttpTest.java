package es.uclm.esi.iso2.cliente.web.administrador.integraciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administrador.integraciones.FabricaIntegraciones;

/**
 * Tests de la atención de peticiones HTTP del CU36, con el {@code HttpExchange} falso común y el servicio real de
 * la fábrica (cuatro sistemas configurados; Admisión no responde).
 */
@DisplayName("CU36 cliente - Atención de peticiones HTTP de las integraciones")
class IntegracionesHttpTest {

    private static final String CONEXION_HCE = "idAdministrador=ADMIN-1&sistema=HCE"
            + "&direccion=https%3A%2F%2Fnueva-hce.hospital.es%2Ffhir&estandar=HL7&activa=si&tiempoEspera=20";

    private final IntegracionesControlador controlador =
            new IntegracionesControlador(FabricaIntegraciones.crearConDatosDeEjemplo());

    private IntercambioFalso atender(IntercambioFalso intercambio) throws IOException {
        IntegracionesHttp.atender(intercambio, controlador);
        return intercambio;
    }

    @Test
    @DisplayName("GET sin administrador muestra el acceso")
    void acceso() throws IOException {
        // Ejecutar
        IntercambioFalso intercambio = atender(IntercambioFalso.get("/integraciones"));
        // Comprobar
        assertAll(
                () -> assertEquals(200, intercambio.getResponseCode()),
                () -> assertTrue(intercambio.html().contains("Abrir las integraciones")),
                () -> assertFalse(intercambio.html().contains("<table>")));
    }

    @Test
    @DisplayName("GET con el administrador muestra los cuatro sistemas sin comprobar y sin alertas")
    void panel() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/integraciones?idAdministrador=ADMIN-1")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<td>Inicio de sesión único (SSO)</td>")),
                () -> assertTrue(html.contains("<td>https://pacs.hospital-ejemplo.es/dicomweb</td>")),
                () -> assertTrue(html.contains("<td>Sin comprobar</td>")),
                () -> assertTrue(html.contains("No se ha perdido la conexión con ningún sistema.")),
                () -> assertFalse(html.contains("role=\"alert\"")));
    }

    @Test
    @DisplayName("GET con un sistema rellena el formulario con su conexión; uno desconocido lo deja vacío")
    void modificarUnaConexion() throws IOException {
        // Ejecutar
        String conocido = atender(IntercambioFalso.get("/integraciones?idAdministrador=ADMIN-1&sistema=RIS_PACS")).html();
        String desconocido = atender(IntercambioFalso.get("/integraciones?idAdministrador=ADMIN-1&sistema=NO-EXISTE")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(conocido.contains("<option value=\"RIS_PACS\" selected>")),
                () -> assertTrue(conocido.contains("<option value=\"DICOM\" selected>")),
                () -> assertTrue(conocido.contains("value=\"https://pacs.hospital-ejemplo.es/dicomweb\"")),
                () -> assertFalse(desconocido.contains(" selected>")));
    }

    @Test
    @DisplayName("GET de alguien que no es administrador muestra el error de permisos")
    void sinPermisos() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/integraciones?idAdministrador=MED-1&sistema=HCE")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Sin permisos")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("POST /conexion guarda y vuelve al panel con el aviso y la conexión nueva en la tabla")
    void guardarConexion() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/integraciones/conexion", CONEXION_HCE)).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Conexión con Historia Clínica Electrónica (HCE) guardada (HL7, activa).")),
                () -> assertTrue(html.contains("<td>https://nueva-hce.hospital.es/fhir</td>")),
                () -> assertTrue(html.contains("<td>20 s</td>")));
    }

    @Test
    @DisplayName("POST /conexion con datos no válidos muestra el error y conserva lo escrito")
    void conexionNoValida() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/integraciones/conexion",
                CONEXION_HCE.replace("estandar=HL7", "estandar=DICOM"))).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Revise los datos")),
                () -> assertTrue(html.contains("solo admite estos estándares: HL7, FHIR.")),
                () -> assertTrue(html.contains("value=\"https://nueva-hce.hospital.es/fhir\"")),
                () -> assertTrue(html.contains("<option value=\"DICOM\" selected>")),
                () -> assertTrue(html.contains("<td>https://hce.hospital-ejemplo.es/fhir</td>")));
    }

    @Test
    @DisplayName("POST /comprobar muestra el aviso de que Admisión no responde y la alerta")
    void comprobar() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/integraciones/comprobar", "idAdministrador=ADMIN-1")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Sin conexión con los servicios del hospital")),
                () -> assertTrue(html.contains("No responde: Admisión.")),
                () -> assertTrue(html.contains("<td>Sin conexión</td>")),
                () -> assertTrue(html.contains("<td>Conectada</td>")),
                () -> assertTrue(html.contains("No se puede conectar con Admisión")));
    }

    @Test
    @DisplayName("POST /comprobar sin permisos muestra el error y no comprueba nada")
    void comprobarSinPermisos() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/integraciones/comprobar", "idAdministrador=PAC-1")).html();
        String despues = atender(IntercambioFalso.get("/integraciones?idAdministrador=ADMIN-1")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Sin permisos")),
                () -> assertTrue(despues.contains("No se ha perdido la conexión con ningún sistema.")));
    }

    @Test
    @DisplayName("Un GET a /conexion o a /comprobar no cambia nada: muestra el panel")
    void getNoCambiaNada() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/integraciones/comprobar?idAdministrador=ADMIN-1")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<td>Sin comprobar</td>")),
                () -> assertFalse(html.contains("<td>Sin conexión</td>")));
    }
}

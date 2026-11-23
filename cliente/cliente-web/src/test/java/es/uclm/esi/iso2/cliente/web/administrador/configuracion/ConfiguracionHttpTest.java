package es.uclm.esi.iso2.cliente.web.administrador.configuracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administrador.configuracion.FabricaConfiguracionSistema;

/**
 * Tests de la atención de peticiones HTTP del CU32, con el {@code HttpExchange} falso común y el servicio
 * real de la fábrica.
 */
@DisplayName("CU32 cliente - Atención de peticiones HTTP de la configuración")
class ConfiguracionHttpTest {

    private static final String TIPO_NUEVO = "idAdministrador=ADMIN-1&codigo=ECO-PELV&nombre=Ecograf%C3%ADa+p%C3%A9lvica"
            + "&modalidad=ECOGRAFIA&preparacion=Vejiga+llena&contraste=si&seguridad=";

    private final ConfiguracionControlador controlador =
            new ConfiguracionControlador(FabricaConfiguracionSistema.crearConDatosDeEjemplo());

    private IntercambioFalso atender(IntercambioFalso intercambio) throws IOException {
        ConfiguracionHttp.atender(intercambio, controlador);
        return intercambio;
    }

    @Test
    @DisplayName("GET sin administrador muestra el acceso")
    void acceso() throws IOException {
        // Ejecutar
        IntercambioFalso intercambio = atender(IntercambioFalso.get("/configuracion"));
        // Comprobar
        assertAll(
                () -> assertEquals(200, intercambio.getResponseCode()),
                () -> assertTrue(intercambio.html().contains("Abrir la configuración")),
                () -> assertFalse(intercambio.html().contains("<table>")));
    }

    @Test
    @DisplayName("GET con el administrador muestra el catálogo y el horario")
    void panel() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/configuracion?idAdministrador=ADMIN-1")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<td>RX-TORAX</td>")),
                () -> assertTrue(html.contains("<td>RM-RODILLA</td>")),
                () -> assertTrue(html.contains("Vigente: lunes, martes, miércoles, jueves, viernes")),
                () -> assertTrue(html.contains("name=\"codigo\" type=\"text\" value=\"\"")));
    }

    @Test
    @DisplayName("GET con un código rellena el formulario para modificar ese tipo; uno desconocido lo deja vacío")
    void modificarUnTipo() throws IOException {
        // Ejecutar
        String conocido = atender(IntercambioFalso.get("/configuracion?idAdministrador=ADMIN-1&codigo=MAMO")).html();
        String desconocido = atender(IntercambioFalso.get("/configuracion?idAdministrador=ADMIN-1&codigo=NO-EXISTE")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(conocido.contains("name=\"codigo\" type=\"text\" value=\"MAMO\"")),
                () -> assertTrue(conocido.contains("<option value=\"MAMOGRAFIA\" selected>")),
                () -> assertTrue(desconocido.contains("name=\"codigo\" type=\"text\" value=\"\"")));
    }

    @Test
    @DisplayName("GET de alguien que no es administrador muestra el error de permisos")
    void sinPermisos() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/configuracion?idAdministrador=MED-1&codigo=MAMO")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Sin permisos")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("POST /tipo-prueba da de alta el tipo y vuelve al panel con el aviso y el tipo en la tabla")
    void altaDeUnTipo() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/configuracion/tipo-prueba", TIPO_NUEVO)).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Tipo de prueba ECO-PELV dado de alta.")),
                () -> assertTrue(html.contains("<td>ECO-PELV</td><td>Ecografía pélvica</td><td>ECOGRAFIA</td>"
                        + "<td>Vejiga llena</td><td>Sí</td><td>No</td>")));
    }

    @Test
    @DisplayName("POST /tipo-prueba con un error vuelve con el mensaje y con lo que había escrito")
    void altaConError() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/configuracion/tipo-prueba",
                "idAdministrador=ADMIN-1&codigo=MAL+CODIGO&nombre=Prueba&modalidad=TAC")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Revise los datos")),
                () -> assertTrue(html.contains("name=\"codigo\" type=\"text\" value=\"MAL CODIGO\"")),
                () -> assertTrue(html.contains("<option value=\"TAC\" selected>")),
                () -> assertFalse(html.contains("<td>MAL CODIGO</td>")));
    }

    @Test
    @DisplayName("POST /horario guarda el horario y lo muestra como vigente")
    void guardarHorario() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/configuracion/horario",
                "idAdministrador=ADMIN-1&dia_SATURDAY=si&apertura=09%3A00&cierre=14%3A00")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Horario de citación guardado")),
                () -> assertTrue(html.contains("Vigente: sábado, de 09:00 a 14:00.")));
    }

    @Test
    @DisplayName("POST /horario con un error vuelve con el mensaje, lo escrito y el horario vigente sin cambiar")
    void horarioConError() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/configuracion/horario",
                "idAdministrador=ADMIN-1&dia_SUNDAY=si&apertura=14%3A00&cierre=09%3A00")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("La hora de apertura debe ser anterior a la de cierre.")),
                () -> assertTrue(html.contains("name=\"apertura\" type=\"time\" value=\"14:00\"")),
                () -> assertTrue(html.contains("Vigente: lunes, martes, miércoles, jueves, viernes, de 08:00 a 20:00.")));
    }

    @Test
    @DisplayName("Una acción de quien no es administrador muestra solo el error de permisos")
    void accionSinPermisos() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/configuracion/tipo-prueba",
                TIPO_NUEVO.replace("ADMIN-1", "ADMVO-1"))).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Sin permisos")),
                () -> assertFalse(html.contains("ECO-PELV")));
    }

    @Test
    @DisplayName("GET a la ruta de una acción no cambia nada: solo muestra el panel")
    void getAUnaAccion() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/configuracion/tipo-prueba?" + TIPO_NUEVO)).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<td>RX-TORAX</td>")),
                () -> assertFalse(html.contains("<td>ECO-PELV</td>")));
    }
}

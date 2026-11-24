package es.uclm.esi.iso2.cliente.web.administracion.agendas;

import java.io.IOException;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administracion.agendas.FabricaGestionAgendaDiaria;
import es.uclm.esi.iso2.servidor.administracion.agendas.IGestionAgendaDiariaService;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CU27 cliente - AgendaDiariaHttp")
class AgendaDiariaHttpTest {

    private AgendaDiariaControlador controlador;
    private final String admin = FabricaGestionAgendaDiaria.ADMINISTRATIVO_EJEMPLO;
    private final String doctor = FabricaGestionAgendaDiaria.MEDICO_EJEMPLO;
    private final String fecha = LocalDate.now().toString();

    @BeforeEach
    void setUp() {
        IGestionAgendaDiariaService servicio = FabricaGestionAgendaDiaria.crearConDatosDeEjemplo();
        controlador = new AgendaDiariaControlador(servicio);
    }

    @Test
    @DisplayName("GET /agenda-diaria muestra formulario de consulta con resultados")
    void getConsulta() throws IOException {
        // Preparar
        IntercambioFalso exchange = IntercambioFalso.get(AgendaDiariaHttp.RUTA_AGENDA_DIARIA + "?idAdministrativo=" + admin
                + "&idDoctor=" + doctor + "&fecha=" + fecha);

        // Ejecutar
        AgendaDiariaHttp.atender(exchange, controlador);

        // Comprobar
        assertEquals(200, exchange.getResponseCode());
        assertTrue(exchange.html().contains("CU27 - Gestión de agenda diaria de los médicos"));
        assertTrue(exchange.html().contains(doctor));
    }

    @Test
    @DisplayName("GET y POST /agenda-diaria/crear")
    void getYPostCrear() throws IOException {
        // GET
        IntercambioFalso getEx = IntercambioFalso.get(AgendaDiariaHttp.RUTA_CREAR + "?idAdministrativo=" + admin);
        AgendaDiariaHttp.atender(getEx, controlador);
        assertEquals(200, getEx.getResponseCode());
        assertTrue(getEx.html().contains("Crear evento en agenda diaria"));

        // POST crear nuevo evento en franja libre (ej. 17:00 a 18:00)
        String body = "idAdministrativo=" + admin + "&idDoctor=" + doctor + "&fecha=" + fecha
                + "&horaInicio=17:00&horaFin=18:00&tipo=DOCENCIA&descripcion=Sesion+clinica";
        IntercambioFalso postEx = IntercambioFalso.post(AgendaDiariaHttp.RUTA_CREAR, body);
        AgendaDiariaHttp.atender(postEx, controlador);

        assertEquals(200, postEx.getResponseCode());
        assertTrue(postEx.html().contains("Evento programado correctamente"));
    }

    @Test
    @DisplayName("POST /agenda-diaria/crear con solapamiento muestra advertencia")
    void postCrearConSolapamiento() throws IOException {
        // El evento de ejemplo EV-EJ-1 va de 09:00 a 11:00. Intentar de 10:00 a 12:00
        String body = "idAdministrativo=" + admin + "&idDoctor=" + doctor + "&fecha=" + fecha
                + "&horaInicio=10:00&horaFin=12:00&tipo=CONSULTA&descripcion=Solape";
        IntercambioFalso postEx = IntercambioFalso.post(AgendaDiariaHttp.RUTA_CREAR, body);
        AgendaDiariaHttp.atender(postEx, controlador);

        assertEquals(200, postEx.getResponseCode());
        assertTrue(postEx.html().contains("Conflicto"), "Debe advertir sobre el solapamiento");
    }

    @Test
    @DisplayName("GET y POST /agenda-diaria/modificar")
    void getYPostModificar() throws IOException {
        // GET modificar EV-EJ-1
        IntercambioFalso getEx = IntercambioFalso.get(AgendaDiariaHttp.RUTA_MODIFICAR
                + "?idAdministrativo=" + admin + "&idEvento=" + FabricaGestionAgendaDiaria.EVENTO_EJEMPLO_ID);
        AgendaDiariaHttp.atender(getEx, controlador);
        assertEquals(200, getEx.getResponseCode());
        assertTrue(getEx.html().contains("Modificar evento de agenda"));

        // POST modificar horario sin solapar
        String body = "idAdministrativo=" + admin + "&idEvento=" + FabricaGestionAgendaDiaria.EVENTO_EJEMPLO_ID
                + "&idDoctor=" + doctor + "&fecha=" + fecha
                + "&horaInicio=09:00&horaFin=10:30&tipo=CONSULTA&descripcion=Ajuste";
        IntercambioFalso postEx = IntercambioFalso.post(AgendaDiariaHttp.RUTA_MODIFICAR, body);
        AgendaDiariaHttp.atender(postEx, controlador);

        assertEquals(200, postEx.getResponseCode());
        assertTrue(postEx.html().contains("modificado correctamente"));
    }
}

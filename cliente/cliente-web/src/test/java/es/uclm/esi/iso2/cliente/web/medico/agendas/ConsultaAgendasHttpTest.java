package es.uclm.esi.iso2.cliente.web.medico.agendas;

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
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.medico.agendas.FabricaConsultaAgendas;

/**
 * Tests de la atención de peticiones HTTP del CU17 con el servicio real de la fábrica y una fecha fija.
 * Con hoy = 16/11/2026, los datos de ejemplo tienen AG-RX-1 y AG-RM-1 mañana y AG-TAC-1 pasado mañana.
 */
@DisplayName("CU17 cliente - Atención de peticiones HTTP de la consulta de agendas")
class ConsultaAgendasHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 16).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final ConsultaAgendasControlador controlador = new ConsultaAgendasControlador(FabricaConsultaAgendas
            .crearConDatosDeEjemplo(new AgendaRepositoryEnMemoria(), new CitaRepositoryEnMemoria(), RELOJ));

    private String atender(String uri) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.get(uri);
        ConsultaAgendasHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin médico muestra el formulario de filtros sin consultar")
    void getSinMedico() throws IOException {
        // Ejecutar
        String html = atender("/consulta-agendas");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Consultar agendas de realización")),
                () -> assertFalse(html.contains("Agendas encontradas")));
    }

    @Test
    @DisplayName("GET con médico y sin filtros lista las tres agendas de ejemplo con sus enlaces")
    void getSinFiltros() throws IOException {
        // Ejecutar
        String html = atender("/consulta-agendas?idMedico=MED-1&desde=&hasta=&modalidad=&codigoTipoPrueba=&idSalaOEquipo=");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Agendas encontradas: 3 · Huecos libres en total: 17")),
                () -> assertTrue(html.contains("idAgenda=AG-RX-1\">Ver agenda AG-RX-1")),
                () -> assertTrue(html.contains("idAgenda=AG-RM-1\">Ver agenda AG-RM-1")),
                () -> assertTrue(html.contains("idAgenda=AG-TAC-1\">Ver agenda AG-TAC-1")));
    }

    @Test
    @DisplayName("GET con filtros por fecha y tipo de prueba deja solo la agenda que cumple")
    void getConFiltros() throws IOException {
        // Ejecutar
        String html = atender("/consulta-agendas?idMedico=MED-2&desde=2026-11-17&hasta=2026-11-17&codigoTipoPrueba=RX-TORAX");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Agendas encontradas: 1 · Huecos libres en total: 7")),
                () -> assertTrue(html.contains("Ver agenda AG-RX-1")),
                () -> assertFalse(html.contains("Ver agenda AG-RM-1")));
    }

    @Test
    @DisplayName("ERR: los errores del servidor se muestran en la página con el formulario")
    void errores() throws IOException {
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(atender("/consulta-agendas?idMedico=ADM-1").contains("Sin permisos")),
                () -> assertTrue(atender("/consulta-agendas?idMedico=MED-1&desde=2026-11-01")
                        .contains("Revise los datos")),
                () -> assertTrue(atender("/consulta-agendas?idMedico=MED-1&codigoTipoPrueba=NO-EXISTE")
                        .contains("Revise los datos")),
                () -> assertTrue(atender("/consulta-agendas?idMedico=MED-1&modalidad=MAMOGRAFIA")
                        .contains(VistaConsultaAgendasHtml.SIN_AGENDAS)));
    }
}

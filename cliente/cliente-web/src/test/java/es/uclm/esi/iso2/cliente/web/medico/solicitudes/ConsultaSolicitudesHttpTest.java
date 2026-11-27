package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ConsultaSolicitudesServiceImpl;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IConsultaSolicitudesService;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU15 cliente - Atención HTTP de la consulta de solicitudes")
class ConsultaSolicitudesHttpTest {

    private final ConsultaSolicitudesControlador controlador = new ConsultaSolicitudesControlador(servicio());

    private static IConsultaSolicitudesService servicio() {
        SolicitudRepositoryEnMemoria repositorio = new SolicitudRepositoryEnMemoria();
        repositorio.guardar(new SolicitudPruebaDiagnostica("SOL-1", "PAC-1", "MED-1", "RX-TORAX", "Indicación",
                "Justificación", Prioridad.ORDINARIA, LocalDateTime.of(2026, 11, 17, 9, 30),
                EstadoSolicitud.PENDIENTE));
        return new ConsultaSolicitudesServiceImpl(new ControlAccesoMedicoEnMemoria(Set.of("MED-1")), repositorio);
    }

    private String atender(String uri) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.get(uri);
        ConsultaSolicitudesHttp.atender(intercambio, controlador);
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin médico solo muestra el formulario")
    void sinMedico() throws IOException {
        String html = atender("/consulta-solicitudes");
        assertTrue(html.contains("Consultar solicitudes de pruebas"));
        assertFalse(html.contains("<table>"));
    }

    @Test
    @DisplayName("GET con filtros lista las solicitudes del médico autorizado")
    void conFiltros() throws IOException {
        String html = atender("/consulta-solicitudes?idMedico=MED-1&filtroPaciente=PAC-1&estado=PENDIENTE");
        assertTrue(html.contains("<td>SOL-1</td>"));
        assertTrue(html.contains("<td>PAC-1</td>"));
        assertTrue(html.contains("<td>RX-TORAX</td>"));
    }

    @Test
    @DisplayName("un usuario no autorizado ve un error de permisos")
    void noAutorizado() throws IOException {
        assertTrue(atender("/consulta-solicitudes?idMedico=MED-2").contains("Sin permisos"));
    }
}

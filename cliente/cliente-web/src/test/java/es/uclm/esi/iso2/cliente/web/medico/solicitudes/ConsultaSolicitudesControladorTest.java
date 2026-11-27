package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaGestionSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IConsultaSolicitudesService;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

@DisplayName("CU15 cliente - Controlador de consulta de solicitudes")
class ConsultaSolicitudesControladorTest {

    private static final List<SolicitudPruebaDiagnostica> RESULTADO = List.of();

    private static final class ServicioFalso implements IConsultaSolicitudesService {
        String medico;
        String paciente;
        LocalDate inicio;
        LocalDate fin;
        EstadoSolicitud estado;
        RuntimeException error;

        @Override
        public List<SolicitudPruebaDiagnostica> consultarSolicitudes(
                String idMedico, String filtroPaciente, LocalDate fechaInicio, LocalDate fechaFin,
                EstadoSolicitud estadoSolicitud) {
            medico = idMedico;
            paciente = filtroPaciente;
            inicio = fechaInicio;
            fin = fechaFin;
            estado = estadoSolicitud;
            if (error != null) {
                throw error;
            }
            return RESULTADO;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final ConsultaSolicitudesControlador controlador = new ConsultaSolicitudesControlador(servicio);

    @Test
    @DisplayName("convierte filtros de fechas y estado, y conserva el identificador de paciente")
    void convierteFiltros() {
        RespuestaConsultaSolicitudes respuesta = controlador.consultar(
                new FormularioConsultaSolicitudes("MED-1", "PAC-1", "2026-11-10", "2026-11-20", "citada"));

        assertTrue(respuesta.esCorrecta());
        assertEquals(RESULTADO, respuesta.solicitudes());
        assertEquals("MED-1", servicio.medico);
        assertEquals("PAC-1", servicio.paciente);
        assertEquals(LocalDate.of(2026, 11, 10), servicio.inicio);
        assertEquals(LocalDate.of(2026, 11, 20), servicio.fin);
        assertEquals(EstadoSolicitud.CITADA, servicio.estado);
    }

    @Test
    @DisplayName("trata fechas o estados no reconocidos como filtros vacíos")
    void filtrosNoReconocidos() {
        controlador.consultar(FormularioConsultaSolicitudes.desdeCampos(
                Map.of("idMedico", "MED-1", "fechaInicio", "no-fecha", "estado", "no-estado")));

        assertNull(servicio.inicio);
        assertNull(servicio.estado);
    }

    @Test
    @DisplayName("traduce el rechazo de permisos sin cambiar el mensaje")
    void traducePermisos() {
        servicio.error = new SecurityException("No autorizado");
        RespuestaConsultaSolicitudes respuesta = controlador.consultar(
                new FormularioConsultaSolicitudes("MED-2", null, null, null, null));

        assertFalse(respuesta.esCorrecta());
        assertEquals(TipoError.PERMISOS, respuesta.tipoError());
        assertEquals("No autorizado", respuesta.mensaje());
    }

    @Test
    @DisplayName("exige servicio y una respuesta válida")
    void argumentosObligatorios() {
        assertThrows(NullPointerException.class, () -> new ConsultaSolicitudesControlador(null));
        assertThrows(NullPointerException.class, () -> RespuestaConsultaSolicitudes.correcta(null));
        assertThrows(NullPointerException.class, () -> RespuestaConsultaSolicitudes.error(null, "x"));
    }
}

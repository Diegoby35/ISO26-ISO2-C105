package es.uclm.esi.iso2.servidor.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU15 - Consulta de solicitudes de pruebas")
class ConsultaSolicitudesServiceTest {

    private static final String MEDICO = "MED-1";
    private RepositorioEspia repositorio;
    private IConsultaSolicitudesService servicio;

    private static final class RepositorioEspia extends SolicitudRepositoryEnMemoria {
        String medicoBuscado;

        @Override
        public List<SolicitudPruebaDiagnostica> buscarPorMedico(String idMedicoPrescriptor) {
            medicoBuscado = idMedicoPrescriptor;
            return super.buscarPorMedico(idMedicoPrescriptor);
        }
    }

    @BeforeEach
    void setUp() {
        repositorio = new RepositorioEspia();
        repositorio.guardar(solicitud("SOL-1", MEDICO, "PAC-1", "2026-11-10T09:00", EstadoSolicitud.PENDIENTE));
        repositorio.guardar(solicitud("SOL-2", MEDICO, "PAC-2", "2026-11-11T09:00", EstadoSolicitud.CITADA));
        repositorio.guardar(solicitud("SOL-3", MEDICO, "PAC-2", "2026-11-12T09:00", EstadoSolicitud.INFORMADA));
        repositorio.guardar(solicitud("SOL-4", "MED-2", "PAC-2", "2026-11-12T10:00", EstadoSolicitud.PENDIENTE));
        servicio = new ConsultaSolicitudesServiceImpl(Set.of(MEDICO)::contains, repositorio);
    }

    @Test
    @DisplayName("consulta exclusivamente el repositorio del médico, en orden reciente y sin exponer otra identidad")
    void soloSolicitudesDelMedico() {
        List<SolicitudPruebaDiagnostica> resultado =
                servicio.consultarSolicitudes(MEDICO, null, null, null, null);

        assertEquals(List.of("SOL-3", "SOL-2", "SOL-1"),
                resultado.stream().map(SolicitudPruebaDiagnostica::idSolicitud).toList());
        assertEquals(MEDICO, repositorio.medicoBuscado);
        assertThrows(UnsupportedOperationException.class, resultado::clear);
    }

    @Test
    @DisplayName("aplica paciente, fechas inclusivas y estado sobre el modelo compartido")
    void aplicaFiltros() {
        List<SolicitudPruebaDiagnostica> resultado = servicio.consultarSolicitudes(
                MEDICO, " pac-2 ", LocalDate.of(2026, 11, 11), LocalDate.of(2026, 11, 11),
                EstadoSolicitud.CITADA);

        assertEquals(List.of("SOL-2"), resultado.stream().map(SolicitudPruebaDiagnostica::idSolicitud).toList());
    }

    @Test
    @DisplayName("el acceso no autorizado se rechaza antes de consultar el repositorio")
    void requiereMedicoAutorizadoAntesDeLeer() {
        ISolicitudRepository repositorioQueFallaSiSeLee = new SolicitudRepositoryEnMemoria() {
            @Override
            public List<SolicitudPruebaDiagnostica> buscarPorMedico(String idMedicoPrescriptor) {
                throw new AssertionError("No debe leerse el repositorio antes de autorizar");
            }
        };
        IConsultaSolicitudesService protegido =
                new ConsultaSolicitudesServiceImpl(Set.of(MEDICO)::contains, repositorioQueFallaSiSeLee);

        assertThrows(SecurityException.class,
                () -> protegido.consultarSolicitudes("MED-2", null, null, null, null));
        assertThrows(SecurityException.class,
                () -> protegido.consultarSolicitudes(" ", null, null, null, null));
    }

    private static SolicitudPruebaDiagnostica solicitud(
            String id, String medico, String paciente, String fecha, EstadoSolicitud estado) {
        return new SolicitudPruebaDiagnostica(id, paciente, medico, "RX-TORAX", "Indicación", "Justificación",
                Prioridad.ORDINARIA, LocalDateTime.parse(fecha), estado);
    }
}

package es.uclm.esi.iso2.servidor.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Repositorio de solicitudes en memoria")
class SolicitudRepositoryEnMemoriaTest {

    private ISolicitudRepository repositorio;

    @BeforeEach
    void setUp() {
        repositorio = new SolicitudRepositoryEnMemoria();
    }

    private static SolicitudPruebaDiagnostica solicitud(String id, EstadoSolicitud estado) {
        return new SolicitudPruebaDiagnostica(id, "PAC-1", "MED-1", "RX-TORAX", "Indicación",
                "Justificación", Prioridad.ORDINARIA, LocalDateTime.of(2026, 11, 14, 10, 0), estado);
    }

    @Test
    @DisplayName("guarda una solicitud y la encuentra por su id")
    void guardaYBuscaPorId() {
        SolicitudPruebaDiagnostica s = solicitud("SOL-1", EstadoSolicitud.PENDIENTE);
        repositorio.guardar(s);

        assertEquals(s, repositorio.buscarPorId("SOL-1").orElseThrow());
    }

    @Test
    @DisplayName("devuelve vacío si el id no existe")
    void idInexistente() {
        assertTrue(repositorio.buscarPorId("SOL-NO-EXISTE").isEmpty());
    }

    @Test
    @DisplayName("guardar con el mismo id sustituye la solicitud anterior")
    void guardarMismoIdSustituye() {
        repositorio.guardar(solicitud("SOL-1", EstadoSolicitud.PENDIENTE));
        repositorio.guardar(solicitud("SOL-1", EstadoSolicitud.CITADA));

        assertEquals(EstadoSolicitud.CITADA, repositorio.buscarPorId("SOL-1").orElseThrow().estado());
    }

    @Test
    @DisplayName("buscarPendientes solo devuelve las solicitudes en estado PENDIENTE")
    void soloPendientes() {
        repositorio.guardar(solicitud("SOL-1", EstadoSolicitud.PENDIENTE));
        repositorio.guardar(solicitud("SOL-2", EstadoSolicitud.CITADA));
        repositorio.guardar(solicitud("SOL-3", EstadoSolicitud.PENDIENTE));
        repositorio.guardar(solicitud("SOL-4", EstadoSolicitud.CANCELADA));

        List<SolicitudPruebaDiagnostica> pendientes = repositorio.buscarPendientes();

        assertEquals(2, pendientes.size());
        assertTrue(pendientes.stream().allMatch(s -> s.estado() == EstadoSolicitud.PENDIENTE));
    }

    @Test
    @DisplayName("sin solicitudes, buscarPendientes devuelve una lista vacía")
    void repositorioVacio() {
        assertTrue(repositorio.buscarPendientes().isEmpty());
    }

    @Test
    @DisplayName("la lista de pendientes no se puede modificar desde fuera")
    void listaInmutable() {
        repositorio.guardar(solicitud("SOL-1", EstadoSolicitud.PENDIENTE));

        assertThrows(UnsupportedOperationException.class, () -> repositorio.buscarPendientes().clear());
    }

    @Test
    @DisplayName("buscarPorId con id nulo devuelve vacío")
    void idNulo() {
        assertTrue(repositorio.buscarPorId(null).isEmpty());
    }

    @Test
    @DisplayName("buscarPorPaciente solo devuelve las solicitudes de ese paciente")
    void porPaciente() {
        repositorio.guardar(solicitud("SOL-1", EstadoSolicitud.PENDIENTE));
        repositorio.guardar(new SolicitudPruebaDiagnostica("SOL-2", "PAC-2", "MED-1", "RX-TORAX", "Indicación",
                "Justificación", Prioridad.ORDINARIA, LocalDateTime.of(2026, 11, 14, 10, 0), EstadoSolicitud.PENDIENTE));

        List<SolicitudPruebaDiagnostica> delPaciente = repositorio.buscarPorPaciente("PAC-1");

        assertEquals(1, delPaciente.size());
        assertEquals("SOL-1", delPaciente.get(0).idSolicitud());
        assertTrue(repositorio.buscarPorPaciente("PAC-NO-EXISTE").isEmpty());
    }

    @Test
    @DisplayName("obtenerTodas incluye solicitudes de todos los estados y devuelve una lista inmutable")
    void obtieneTodasLasSolicitudes() {
        repositorio.guardar(solicitud("SOL-1", EstadoSolicitud.PENDIENTE));
        repositorio.guardar(solicitud("SOL-2", EstadoSolicitud.REALIZADA));

        List<SolicitudPruebaDiagnostica> todas = repositorio.obtenerTodas();

        assertEquals(2, todas.size());
        assertTrue(todas.stream().anyMatch(s -> s.estado() == EstadoSolicitud.PENDIENTE));
        assertTrue(todas.stream().anyMatch(s -> s.estado() == EstadoSolicitud.REALIZADA));
        assertThrows(UnsupportedOperationException.class, todas::clear);
    }

    @Test
    @DisplayName("buscarPorMedico solo devuelve las solicitudes de ese médico prescriptor")
    void porMedico() {
        repositorio.guardar(solicitud("SOL-1", EstadoSolicitud.PENDIENTE));
        repositorio.guardar(new SolicitudPruebaDiagnostica("SOL-2", "PAC-1", "MED-2", "RX-TORAX", "Indicación",
                "Justificación", Prioridad.ORDINARIA, LocalDateTime.of(2026, 11, 14, 10, 0), EstadoSolicitud.PENDIENTE));

        List<SolicitudPruebaDiagnostica> delMedico = repositorio.buscarPorMedico("MED-2");

        assertEquals(1, delMedico.size());
        assertEquals("SOL-2", delMedico.get(0).idSolicitud());
    }

    @Test
    @DisplayName("conEstado devuelve una copia con el nuevo estado y el resto de datos iguales")
    void conEstado() {
        SolicitudPruebaDiagnostica original = solicitud("SOL-1", EstadoSolicitud.PENDIENTE);

        SolicitudPruebaDiagnostica citada = original.conEstado(EstadoSolicitud.CITADA);

        assertEquals(EstadoSolicitud.CITADA, citada.estado());
        assertEquals(EstadoSolicitud.PENDIENTE, original.estado());
        assertEquals(original, citada.conEstado(EstadoSolicitud.PENDIENTE));
        assertThrows(NullPointerException.class, () -> original.conEstado(null));
    }
}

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
}

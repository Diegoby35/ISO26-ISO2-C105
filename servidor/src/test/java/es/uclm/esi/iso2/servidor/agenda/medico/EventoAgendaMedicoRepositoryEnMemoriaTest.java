package es.uclm.esi.iso2.servidor.agenda.medico;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CU27 - Repositorio EventoAgendaMedicoEnMemoria")
class EventoAgendaMedicoRepositoryEnMemoriaTest {

    private EventoAgendaMedicoRepositoryEnMemoria repo;
    private final LocalDate hoy = LocalDate.of(2026, 11, 24);
    private final LocalDate manana = hoy.plusDays(1);

    @BeforeEach
    void setUp() {
        repo = new EventoAgendaMedicoRepositoryEnMemoria();
    }

    @Test
    @DisplayName("Guardar y buscar por id")
    void guardarYBuscarPorId() {
        // Preparar
        EventoAgendaMedico e = new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "Desc");

        // Ejecutar
        repo.guardar(e);

        // Comprobar
        assertTrue(repo.buscarPorId("EV-1").isPresent());
        assertEquals("MED-1", repo.buscarPorId("EV-1").get().getIdDoctor());
        assertTrue(repo.buscarPorId("INEXISTENTE").isEmpty());
        assertTrue(repo.buscarPorId(null).isEmpty());
        assertTrue(repo.buscarPorId("   ").isEmpty());
    }

    @Test
    @DisplayName("Buscar eventos por doctor y fecha ordenados")
    void buscarPorDoctorYFecha() {
        // Preparar
        EventoAgendaMedico e2 = new EventoAgendaMedico("EV-2", "MED-1", hoy, LocalTime.of(11, 0), LocalTime.of(12, 0), TipoEvento.REUNION, "Comite");
        EventoAgendaMedico e1 = new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "Desc");
        EventoAgendaMedico eOtroDoc = new EventoAgendaMedico("EV-3", "MED-2", hoy, LocalTime.of(8, 0), LocalTime.of(9, 0), TipoEvento.GUARDIA, "G");
        EventoAgendaMedico eOtroDia = new EventoAgendaMedico("EV-4", "MED-1", manana, LocalTime.of(8, 0), LocalTime.of(9, 0), TipoEvento.GUARDIA, "G");

        repo.guardar(e2);
        repo.guardar(e1);
        repo.guardar(eOtroDoc);
        repo.guardar(eOtroDia);

        // Ejecutar
        List<EventoAgendaMedico> lista = repo.buscarPorDoctorYFecha("MED-1", hoy);

        // Comprobar
        assertEquals(2, lista.size());
        assertEquals("EV-1", lista.get(0).getId());
        assertEquals("EV-2", lista.get(1).getId());
        assertTrue(repo.buscarPorDoctorYFecha(null, hoy).isEmpty());
        assertTrue(repo.buscarPorDoctorYFecha("MED-1", null).isEmpty());
    }

    @Test
    @DisplayName("Buscar por doctor en todas las fechas")
    void buscarPorDoctor() {
        // Preparar
        EventoAgendaMedico e1 = new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "D");
        EventoAgendaMedico e2 = new EventoAgendaMedico("EV-2", "MED-1", manana, LocalTime.of(8, 0), LocalTime.of(9, 0), TipoEvento.CONSULTA, "D");
        repo.guardar(e1);
        repo.guardar(e2);

        // Ejecutar
        List<EventoAgendaMedico> lista = repo.buscarPorDoctor("MED-1");

        // Comprobar
        assertEquals(2, lista.size());
        assertEquals(2, repo.obtenerTodos().size());
        assertTrue(repo.buscarPorDoctor(null).isEmpty());
    }
}

package es.uclm.esi.iso2.servidor.cita;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@DisplayName("Pruebas unitarias de CitaRepositoryEnMemoria")
class CitaRepositoryEnMemoriaTest {

    private CitaRepositoryEnMemoria repo;
    private LocalDateTime fechaBase;

    @BeforeEach
    void setUp() {
        // Preparar
        repo = new CitaRepositoryEnMemoria();
        fechaBase = LocalDateTime.of(2026, 12, 1, 9, 30);
    }

    @Test
    @DisplayName("Guardar y recuperar cita por ID")
    void guardarYBuscarPorId() {
        // Preparar
        Cita cita = new Cita("C-1", "PAC-1", TipoCita.CONSULTA, "DOC-1", "CONS-1", fechaBase);

        // Ejecutar
        repo.guardar(cita);
        Optional<Cita> resultado = repo.buscarPorId("C-1");

        // Comprobar
        assertTrue(resultado.isPresent());
        assertEquals("C-1", resultado.get().getId());
    }

    @Test
    @DisplayName("Guardar cita nula lanza IllegalArgumentException")
    void guardarCitaNulaLanzaExcepcion() {
        // Preparar, Ejecutar y Comprobar
        assertThrows(IllegalArgumentException.class, () -> repo.guardar(null));
    }

    @Test
    @DisplayName("Detectar conflicto de doctor en la misma fecha y hora")
    void detectarConflictoDoctor() {
        // Preparar
        Cita cita = new Cita("C-1", "PAC-1", TipoCita.CONSULTA, "DOC-1", "CONS-1", fechaBase);
        repo.guardar(cita);

        // Ejecutar
        boolean conflictoMismoMomento = repo.existeConflictoDoctor("DOC-1", fechaBase, null);
        boolean conflictoOtroMomento = repo.existeConflictoDoctor("DOC-1", fechaBase.plusHours(1), null);
        boolean conflictoExcluyendoCita = repo.existeConflictoDoctor("DOC-1", fechaBase, "C-1");

        // Comprobar
        assertAll(
                () -> assertTrue(conflictoMismoMomento, "Debe haber conflicto en el mismo horario"),
                () -> assertFalse(conflictoOtroMomento, "No debe haber conflicto en horarios distintos"),
                () -> assertFalse(conflictoExcluyendoCita, "No debe haber conflicto al excluir la propia cita a reprogramar")
        );
    }

    @Test
    @DisplayName("D-12: Las citas realizadas se conservan en el repositorio para el historial")
    void citasRealizadasPermanecenEnRepositorio() {
        // Preparar
        Cita cita = new Cita("C-10", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX", fechaBase);
        cita.marcarRealizada();
        repo.guardar(cita);

        // Ejecutar
        List<Cita> historial = repo.buscarPorPaciente("PAC-1");

        // Comprobar
        assertAll(
                () -> assertEquals(1, historial.size()),
                () -> assertEquals(EstadoCita.REALIZADA, historial.get(0).getEstado())
        );
    }

    @Test
    @DisplayName("Búsquedas por sala, doctor y todas las citas")
    void consultasPorCriteriosDiversos() {
        // Preparar
        Cita c1 = new Cita("C-20", "PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-A", fechaBase);
        Cita c2 = new Cita("C-21", "PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-A", fechaBase.plusDays(1));
        repo.guardar(c1);
        repo.guardar(c2);

        // Ejecutar y Comprobar
        assertAll(
                () -> assertEquals(2, repo.buscarPorSalaOEquipo("SALA-A").size()),
                () -> assertTrue(repo.buscarPorSalaOEquipo(null).isEmpty()),
                () -> assertTrue(repo.buscarPorSalaOEquipo("   ").isEmpty()),
                () -> assertEquals(1, repo.buscarPorDoctor("DOC-1").size()),
                () -> assertTrue(repo.buscarPorDoctor(null).isEmpty()),
                () -> assertTrue(repo.buscarPorDoctor("   ").isEmpty()),
                () -> assertTrue(repo.buscarPorPaciente(null).isEmpty()),
                () -> assertTrue(repo.buscarPorPaciente("   ").isEmpty()),
                () -> assertTrue(repo.buscarPorId(null).isEmpty()),
                () -> assertTrue(repo.buscarPorId("   ").isEmpty()),
                () -> assertEquals(2, repo.obtenerTodas().size())
        );

        // Limpiar
        repo.limpiar();
        assertEquals(0, repo.obtenerTodas().size());
    }

    @Test
    @DisplayName("Detección de conflictos con valores nulos o citas canceladas")
    void conflictosConValoresNulosYEstados() {
        // Preparar
        Cita c = new Cita("C-30", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-X", fechaBase);
        c.cancelar();
        repo.guardar(c);

        // Comprobar
        assertAll(
                () -> assertFalse(repo.existeConflictoPaciente(null, fechaBase, null)),
                () -> assertFalse(repo.existeConflictoPaciente("PAC-1", null, null)),
                () -> assertFalse(repo.existeConflictoPaciente("PAC-1", fechaBase, null), "Cita cancelada no genera conflicto"),
                () -> assertFalse(repo.existeConflictoDoctor(null, fechaBase, null)),
                () -> assertFalse(repo.existeConflictoDoctor("DOC-1", null, null)),
                () -> assertFalse(repo.existeConflictoSala(null, fechaBase, null)),
                () -> assertFalse(repo.existeConflictoSala("SALA-X", null, null)),
                () -> assertFalse(repo.existeConflictoSala("SALA-X", fechaBase, null), "Cita cancelada no genera conflicto en sala")
        );
    }
}

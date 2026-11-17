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
}

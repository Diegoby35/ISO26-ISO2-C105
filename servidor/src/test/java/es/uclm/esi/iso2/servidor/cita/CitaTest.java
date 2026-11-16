package es.uclm.esi.iso2.servidor.cita;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

@DisplayName("Pruebas unitarias de la entidad Cita")
class CitaTest {

    private LocalDateTime fechaBase;

    @BeforeEach
    void setUp() {
        // Preparar
        fechaBase = LocalDateTime.of(2026, 12, 1, 10, 0);
    }

    @Nested
    @DisplayName("Criterio CA1: Variación según tipo de cita en construcción")
    class ConstruccionCitaTest {

        @Test
        @DisplayName("Crear consulta médica con doctor válido tiene éxito")
        void crearConsultaConDoctorValido() {
            // Preparar
            String id = "CITA-001";
            String paciente = "PAC-100";
            String doctor = "DOC-200";

            // Ejecutar
            Cita cita = new Cita(id, paciente, TipoCita.CONSULTA, doctor, "CONSULTA-1", fechaBase);

            // Comprobar
            assertAll(
                    () -> assertEquals("CITA-001", cita.getId()),
                    () -> assertEquals("PAC-100", cita.getIdPaciente()),
                    () -> assertEquals(TipoCita.CONSULTA, cita.getTipo()),
                    () -> assertEquals("DOC-200", cita.getIdDoctor()),
                    () -> assertEquals(EstadoCita.PROGRAMADA, cita.getEstado())
            );
        }

        @Test
        @DisplayName("Crear consulta médica sin doctor lanza IllegalArgumentException")
        void crearConsultaSinDoctorFalla() {
            // Preparar
            String id = "CITA-002";
            String paciente = "PAC-100";

            // Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () ->
                    new Cita(id, paciente, TipoCita.CONSULTA, null, "CONSULTA-1", fechaBase)
            );
        }

        @Test
        @DisplayName("Crear prueba diagnóstica sin doctor asignado es válido")
        void crearPruebaDiagnosticaSinDoctorValido() {
            // Preparar
            String id = "CITA-003";
            String paciente = "PAC-100";

            // Ejecutar
            Cita cita = new Cita(id, paciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RAYOS-X", fechaBase);

            // Comprobar
            assertAll(
                    () -> assertEquals(TipoCita.PRUEBA_DIAGNOSTICA, cita.getTipo()),
                    () -> assertNull(cita.getIdDoctor()),
                    () -> assertEquals("SALA-RAYOS-X", cita.getIdSalaOEquipo())
            );
        }

        @Test
        @DisplayName("Crear cita con identificador nulo o vacío lanza IllegalArgumentException")
        void crearCitaConIdInvalidoFalla() {
            // Preparar y Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () ->
                    new Cita(null, "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase)
            );
            assertThrows(IllegalArgumentException.class, () ->
                    new Cita("   ", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase)
            );
        }

        @Test
        @DisplayName("Crear cita sin paciente lanza IllegalArgumentException")
        void crearCitaSinPacienteFalla() {
            // Preparar y Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () ->
                    new Cita("CITA-01", null, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase)
            );
        }

        @Test
        @DisplayName("Crear cita sin fecha y hora lanza IllegalArgumentException")
        void crearCitaSinFechaFalla() {
            // Preparar y Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () ->
                    new Cita("CITA-01", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", null)
            );
        }
    }

    @Nested
    @DisplayName("Criterio CA2 y D-12: Ciclo de vida y marcado como realizada")
    class CicloDeVidaTest {

        @Test
        @DisplayName("Marcar como realizada cambia el estado a REALIZADA")
        void marcarRealizadaExitoso() {
            // Preparar
            Cita cita = new Cita("CITA-10", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase);

            // Ejecutar
            cita.marcarRealizada();

            // Comprobar
            assertEquals(EstadoCita.REALIZADA, cita.getEstado());
        }

        @Test
        @DisplayName("Marcar dos veces como realizada lanza IllegalStateException")
        void noSePuedeRealizarDosVeces() {
            // Preparar
            Cita cita = new Cita("CITA-11", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase);
            cita.marcarRealizada();

            // Ejecutar y Comprobar
            assertThrows(IllegalStateException.class, cita::marcarRealizada);
        }

        @Test
        @DisplayName("Marcar como realizada una cita cancelada lanza IllegalStateException")
        void noSePuedeRealizarCitaCancelada() {
            // Preparar
            Cita cita = new Cita("CITA-12", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase);
            cita.cancelar();

            // Ejecutar y Comprobar
            assertThrows(IllegalStateException.class, cita::marcarRealizada);
        }
    }

    @Nested
    @DisplayName("Criterio CA3: Reprogramación de citas")
    class ReprogramacionTest {

        @Test
        @DisplayName("Reprogramar cita actualiza solo fecha/hora y pasa a REPROGRAMADA")
        void reprogramarCitaValida() {
            // Preparar
            Cita cita = new Cita("CITA-20", "PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", fechaBase);
            LocalDateTime nuevaFecha = fechaBase.plusDays(2).plusHours(1);

            // Ejecutar
            cita.reprogramar(nuevaFecha);

            // Comprobar
            assertAll(
                    () -> assertEquals(nuevaFecha, cita.getFechaHora()),
                    () -> assertEquals(EstadoCita.REPROGRAMADA, cita.getEstado()),
                    () -> assertEquals("PAC-1", cita.getIdPaciente(), "El paciente no debe cambiar"),
                    () -> assertEquals("DOC-1", cita.getIdDoctor(), "El doctor no debe cambiar"),
                    () -> assertEquals(TipoCita.CONSULTA, cita.getTipo(), "El tipo no debe cambiar")
            );
        }

        @Test
        @DisplayName("Reprogramar con fecha nula lanza IllegalArgumentException")
        void reprogramarConFechaNulaFalla() {
            // Preparar
            Cita cita = new Cita("CITA-21", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase);

            // Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () -> cita.reprogramar(null));
        }

        @Test
        @DisplayName("No se puede reprogramar una cita ya REALIZADA")
        void reprogramarCitaRealizadaFalla() {
            // Preparar
            Cita cita = new Cita("CITA-22", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase);
            cita.marcarRealizada();

            // Ejecutar y Comprobar
            assertThrows(IllegalStateException.class, () -> cita.reprogramar(fechaBase.plusDays(1)));
        }

        @Test
        @DisplayName("No se puede reprogramar una cita CANCELADA")
        void reprogramarCitaCanceladaFalla() {
            // Preparar
            Cita cita = new Cita("CITA-23", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase);
            cita.cancelar();

            // Ejecutar y Comprobar
            assertThrows(IllegalStateException.class, () -> cita.reprogramar(fechaBase.plusDays(1)));
        }

        @Test
        @DisplayName("Cancelar una cita la pone en CANCELADA y no permite cancelarla si ya fue REALIZADA")
        void cancelarCitaComportamiento() {
            // Preparar
            Cita cita = new Cita("CITA-24", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase);
            cita.cancelar();
            assertEquals(EstadoCita.CANCELADA, cita.getEstado());

            Cita citaRealizada = new Cita("CITA-25", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaBase);
            citaRealizada.marcarRealizada();
            assertThrows(IllegalStateException.class, citaRealizada::cancelar);
        }

        @Test
        @DisplayName("Equals, HashCode y ToString de Cita")
        void contratosEqualsYToString() {
            // Preparar
            Cita c1 = new Cita("CITA-30", "PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", fechaBase);
            Cita c2 = new Cita("CITA-30", "PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", fechaBase);
            Cita c3 = new Cita("CITA-31", "PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", fechaBase);

            // Comprobar
            assertAll(
                    () -> assertEquals(c1, c1),
                    () -> assertEquals(c1, c2),
                    () -> assertNotEquals(c1, c3),
                    () -> assertNotEquals(c1, null),
                    () -> assertNotEquals(c1, "un string"),
                    () -> assertEquals(c1.hashCode(), c2.hashCode()),
                    () -> assertTrue(c1.toString().contains("CITA-30"))
            );
        }
    }
}

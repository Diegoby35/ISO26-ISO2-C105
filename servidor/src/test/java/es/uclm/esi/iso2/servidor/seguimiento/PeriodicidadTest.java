package es.uclm.esi.iso2.servidor.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests de la periodicidad explícita del seguimiento (CU12, D-07, D-28). */
@DisplayName("CU12 - Periodicidad del seguimiento")
class PeriodicidadTest {

    private static final LocalDate INICIO = LocalDate.of(2026, 12, 1);

    @Nested
    @DisplayName("Validación al construirla")
    class Validacion {

        @ParameterizedTest(name = "VL: intervalo {0} es válido")
        @ValueSource(ints = {1, 2, 59, 60})
        void intervalosValidos(int intervalo) {
            // Ejecutar y comprobar
            assertDoesNotThrow(() -> new Periodicidad(intervalo, UnidadPeriodicidad.MESES, null));
        }

        @ParameterizedTest(name = "VL/CE: intervalo {0} no es válido")
        @ValueSource(ints = {Integer.MIN_VALUE, -1, 0, 61})
        void intervalosNoValidos(int intervalo) {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> new Periodicidad(intervalo, UnidadPeriodicidad.SEMANAS, null));
        }

        @ParameterizedTest(name = "VL: {0} revisiones son válidas")
        @ValueSource(ints = {1, 2, 19, 20})
        void revisionesValidas(int revisiones) {
            // Ejecutar y comprobar
            assertDoesNotThrow(() -> new Periodicidad(3, UnidadPeriodicidad.MESES, revisiones));
        }

        @ParameterizedTest(name = "VL/CE: {0} revisiones no son válidas")
        @ValueSource(ints = {-1, 0, 21})
        void revisionesNoValidas(int revisiones) {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> new Periodicidad(3, UnidadPeriodicidad.MESES, revisiones));
        }

        @Test
        @DisplayName("ERR: sin unidad no es válida")
        void sinUnidad() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> new Periodicidad(3, null, null));
        }

        @Test
        @DisplayName("Sin número de revisiones es indefinida; con número, no")
        void indefinida() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(new Periodicidad(1, UnidadPeriodicidad.MESES, null).esIndefinida()),
                    () -> assertFalse(new Periodicidad(1, UnidadPeriodicidad.MESES, 2).esIndefinida()));
        }
    }

    @Nested
    @DisplayName("Fechas previstas de las revisiones")
    class FechasPrevistas {

        @Test
        @DisplayName("Cada 2 semanas desde el inicio")
        void semanas() {
            // Preparar
            Periodicidad periodicidad = new Periodicidad(2, UnidadPeriodicidad.SEMANAS, null);
            // Ejecutar
            List<LocalDate> fechas = periodicidad.fechasPrevistas(INICIO, INICIO, 3);
            // Comprobar
            assertEquals(List.of(INICIO, INICIO.plusWeeks(2), INICIO.plusWeeks(4)), fechas);
        }

        @Test
        @DisplayName("Cada 6 meses, contando solo las de hoy en adelante")
        void soloFuturas() {
            // Preparar
            Periodicidad periodicidad = new Periodicidad(6, UnidadPeriodicidad.MESES, null);
            // Ejecutar
            List<LocalDate> fechas = periodicidad.fechasPrevistas(INICIO, INICIO.plusMonths(7), 2);
            // Comprobar
            assertEquals(List.of(INICIO.plusMonths(12), INICIO.plusMonths(18)), fechas);
        }

        @Test
        @DisplayName("VL: la revisión que cae justo hoy se incluye")
        void incluyeHoy() {
            // Preparar
            Periodicidad periodicidad = new Periodicidad(1, UnidadPeriodicidad.MESES, null);
            // Ejecutar
            List<LocalDate> fechas = periodicidad.fechasPrevistas(INICIO, INICIO.plusMonths(1), 1);
            // Comprobar
            assertEquals(List.of(INICIO.plusMonths(1)), fechas);
        }

        @Test
        @DisplayName("Con número de revisiones no se pasa del total")
        void limitadaPorRevisiones() {
            // Preparar
            Periodicidad periodicidad = new Periodicidad(3, UnidadPeriodicidad.MESES, 2);
            // Ejecutar
            List<LocalDate> fechas = periodicidad.fechasPrevistas(INICIO, INICIO, 5);
            // Comprobar
            assertEquals(List.of(INICIO, INICIO.plusMonths(3)), fechas);
        }

        @Test
        @DisplayName("Un seguimiento ya terminado no tiene fechas previstas")
        void terminado() {
            // Preparar
            Periodicidad periodicidad = new Periodicidad(1, UnidadPeriodicidad.SEMANAS, 2);
            // Ejecutar y comprobar
            assertTrue(periodicidad.fechasPrevistas(INICIO, INICIO.plusWeeks(2), 3).isEmpty());
        }

        @Test
        @DisplayName("VL: un máximo de 0 devuelve una lista vacía")
        void maximoCero() {
            // Ejecutar y comprobar
            assertTrue(new Periodicidad(1, UnidadPeriodicidad.MESES, null)
                    .fechasPrevistas(INICIO, INICIO, 0).isEmpty());
        }
    }
}

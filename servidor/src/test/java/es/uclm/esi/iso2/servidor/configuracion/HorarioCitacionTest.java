package es.uclm.esi.iso2.servidor.configuracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests del horario de citación del CU32 (D-25): reglas del propio horario y qué momentos permite. */
@DisplayName("CU32 - Horario de citación")
class HorarioCitacionTest {

    /** Lunes 23 de noviembre de 2026. */
    private static final LocalDate LUNES = LocalDate.of(2026, 11, 23);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 11, 29);

    private final HorarioCitacion deEjemplo = HorarioCitacion.deEjemplo();

    @Nested
    @DisplayName("Qué momentos permite")
    class Permite {

        @Test
        @DisplayName("VL: la apertura está incluida y el cierre excluido")
        void limitesDeLaFranja() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertFalse(deEjemplo.permite(LUNES.atTime(7, 59))),
                    () -> assertTrue(deEjemplo.permite(LUNES.atTime(8, 0))),
                    () -> assertTrue(deEjemplo.permite(LUNES.atTime(19, 59))),
                    () -> assertFalse(deEjemplo.permite(LUNES.atTime(20, 0))));
        }

        @Test
        @DisplayName("CE: un día que no es laborable no se permite, aunque la hora esté dentro de la franja")
        void diaNoLaborable() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(deEjemplo.permite(LUNES.plusDays(4).atTime(10, 0))),
                    () -> assertFalse(deEjemplo.permite(LUNES.plusDays(5).atTime(10, 0))),
                    () -> assertFalse(deEjemplo.permite(DOMINGO.atTime(10, 0))));
        }

        @Test
        @DisplayName("VL: sin restricciones permite cualquier día desde las 0:00 hasta el último instante")
        void sinRestricciones() {
            // Preparar
            HorarioCitacion libre = HorarioCitacion.sinRestricciones();
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(libre.permite(DOMINGO.atStartOfDay())),
                    () -> assertTrue(libre.permite(DOMINGO.atTime(LocalTime.MAX))),
                    () -> assertEquals(7, libre.diasLaborables().size()));
        }

        @Test
        @DisplayName("ERR: sin fecha no se puede comprobar")
        void sinFecha() {
            // Ejecutar y comprobar
            assertThrows(NullPointerException.class, () -> deEjemplo.permite(null));
        }
    }

    @Nested
    @DisplayName("Reglas del horario")
    class Reglas {

        @Test
        @DisplayName("ERR: rechaza un horario sin días, sin horas o con la apertura igual o posterior al cierre")
        void horariosNoValidos() {
            // Preparar
            Set<DayOfWeek> lunes = EnumSet.of(DayOfWeek.MONDAY);
            LocalTime nueve = LocalTime.of(9, 0);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> new HorarioCitacion(null, nueve, nueve.plusHours(1))),
                    () -> assertThrows(IllegalArgumentException.class, () -> new HorarioCitacion(Set.of(), nueve, nueve.plusHours(1))),
                    () -> assertThrows(IllegalArgumentException.class, () -> new HorarioCitacion(lunes, null, nueve)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new HorarioCitacion(lunes, nueve, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new HorarioCitacion(lunes, nueve, nueve)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new HorarioCitacion(lunes, nueve, nueve.minusMinutes(1))));
        }

        @Test
        @DisplayName("CE: es inmutable: cambiar el conjunto original no cambia el horario")
        void esInmutable() {
            // Preparar
            Set<DayOfWeek> dias = EnumSet.of(DayOfWeek.MONDAY);
            HorarioCitacion horario = new HorarioCitacion(dias, LocalTime.of(9, 0), LocalTime.of(10, 0));
            // Ejecutar
            dias.add(DayOfWeek.SUNDAY);
            // Comprobar
            assertAll(
                    () -> assertEquals(Set.of(DayOfWeek.MONDAY), horario.diasLaborables()),
                    () -> assertThrows(UnsupportedOperationException.class,
                            () -> horario.diasLaborables().add(DayOfWeek.TUESDAY)));
        }
    }

    @Test
    @DisplayName("CE: los parámetros en memoria devuelven el último horario guardado")
    void parametrosEnMemoria() {
        // Preparar
        ParametrosCitacionEnMemoria parametros = new ParametrosCitacionEnMemoria(deEjemplo);
        HorarioCitacion nuevo = new HorarioCitacion(EnumSet.of(DayOfWeek.SATURDAY), LocalTime.of(9, 0), LocalTime.of(14, 0));
        // Ejecutar
        parametros.guardarHorario(nuevo);
        // Comprobar
        assertAll(
                () -> assertEquals(nuevo, parametros.horario()),
                () -> assertThrows(NullPointerException.class, () -> parametros.guardarHorario(null)),
                () -> assertThrows(NullPointerException.class, () -> new ParametrosCitacionEnMemoria(null)));
    }
}

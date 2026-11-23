package es.uclm.esi.iso2.servidor.agenda.medico;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CU27 - Modelo EventoAgendaMedico")
class EventoAgendaMedicoTest {

    private final LocalDate hoy = LocalDate.of(2026, 11, 24);

    @Nested
    @DisplayName("Creación y validación de campos")
    class CreacionYValidacion {

        @Test
        @DisplayName("Crear evento con todos los campos válidos")
        void crearEventoValido() {
            // Preparar y Ejecutar
            EventoAgendaMedico evento = new EventoAgendaMedico(
                    "EV-1", "MED-1", hoy,
                    LocalTime.of(9, 0), LocalTime.of(10, 30),
                    TipoEvento.CONSULTA, "Consulta general"
            );

            // Comprobar
            assertEquals("EV-1", evento.getId());
            assertEquals("MED-1", evento.getIdDoctor());
            assertEquals(hoy, evento.getFecha());
            assertEquals(LocalTime.of(9, 0), evento.getHoraInicio());
            assertEquals(LocalTime.of(10, 30), evento.getHoraFin());
            assertEquals(TipoEvento.CONSULTA, evento.getTipo());
            assertEquals("Consulta general", evento.getDescripcion());
        }

        @Test
        @DisplayName("Rechazar evento con id nulo o vacío")
        void rechazarIdInvalido() {
            // Preparar, Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () ->
                    new EventoAgendaMedico(null, "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "desc"));
            assertThrows(IllegalArgumentException.class, () ->
                    new EventoAgendaMedico("   ", "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "desc"));
        }

        @Test
        @DisplayName("Rechazar evento con idDoctor nulo o vacío")
        void rechazarDoctorInvalido() {
            // Preparar, Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () ->
                    new EventoAgendaMedico("EV-1", null, hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "desc"));
            assertThrows(IllegalArgumentException.class, () ->
                    new EventoAgendaMedico("EV-1", "   ", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "desc"));
        }

        @Test
        @DisplayName("Rechazar evento con fecha o tipo nulos")
        void rechazarFechaOTipoNulo() {
            // Preparar, Ejecutar y Comprobar
            assertThrows(NullPointerException.class, () ->
                    new EventoAgendaMedico("EV-1", "MED-1", null, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "desc"));
            assertThrows(NullPointerException.class, () ->
                    new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), null, "desc"));
        }

        @Test
        @DisplayName("Rechazar evento con horas incoherentes (inicio posterior o igual a fin)")
        void rechazarHorasIncoherentes() {
            // Preparar, Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () ->
                    new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(10, 0), LocalTime.of(9, 0), TipoEvento.CONSULTA, "desc"));
            assertThrows(IllegalArgumentException.class, () ->
                    new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(10, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "desc"));
        }

        @Test
        @DisplayName("Descripción nula o en blanco se normaliza a cadena vacía")
        void descripcionOpcional() {
            // Preparar y Ejecutar
            EventoAgendaMedico e1 = new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.GUARDIA, null);
            EventoAgendaMedico e2 = new EventoAgendaMedico("EV-2", "MED-1", hoy, LocalTime.of(10, 0), LocalTime.of(11, 0), TipoEvento.GUARDIA, "   ");

            // Comprobar
            assertEquals("", e1.getDescripcion());
            assertEquals("", e2.getDescripcion());
        }
    }

    @Nested
    @DisplayName("Modificación y solapamiento")
    class ModificacionYSolapamiento {

        @Test
        @DisplayName("Modificar evento con datos válidos")
        void modificarEventoValido() {
            // Preparar
            EventoAgendaMedico evento = new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "Ini");

            // Ejecutar
            evento.modificar(LocalTime.of(11, 0), LocalTime.of(12, 30), TipoEvento.DOCENCIA, "Clase");

            // Comprobar
            assertEquals(LocalTime.of(11, 0), evento.getHoraInicio());
            assertEquals(LocalTime.of(12, 30), evento.getHoraFin());
            assertEquals(TipoEvento.DOCENCIA, evento.getTipo());
            assertEquals("Clase", evento.getDescripcion());
        }

        @Test
        @DisplayName("Rechazar modificación con horas incoherentes o tipo nulo")
        void rechazarModificacionInvalida() {
            // Preparar
            EventoAgendaMedico evento = new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "Ini");

            // Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () ->
                    evento.modificar(LocalTime.of(10, 0), LocalTime.of(9, 0), TipoEvento.DOCENCIA, "Clase"));
            assertThrows(NullPointerException.class, () ->
                    evento.modificar(LocalTime.of(10, 0), LocalTime.of(11, 0), null, "Clase"));
        }

        @Test
        @DisplayName("Comprobar detección de solapamiento en varios casos de frontera")
        void detectarSolapamientos() {
            // Preparar: Evento de 10:00 a 12:00
            EventoAgendaMedico evento = new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(10, 0), LocalTime.of(12, 0), TipoEvento.CONSULTA, "Test");

            // Ejecutar y Comprobar
            // Totalmente contenido: 10:30 a 11:30 -> solapa
            assertTrue(evento.solapaCon(LocalTime.of(10, 30), LocalTime.of(11, 30)));
            // Que lo contiene: 09:00 a 13:00 -> solapa
            assertTrue(evento.solapaCon(LocalTime.of(9, 0), LocalTime.of(13, 0)));
            // Solapa inicio: 09:30 a 10:30 -> solapa
            assertTrue(evento.solapaCon(LocalTime.of(9, 30), LocalTime.of(10, 30)));
            // Solapa fin: 11:30 a 12:30 -> solapa
            assertTrue(evento.solapaCon(LocalTime.of(11, 30), LocalTime.of(12, 30)));
            // Justo antes (termina a las 10:00) -> NO solapa
            assertFalse(evento.solapaCon(LocalTime.of(8, 0), LocalTime.of(10, 0)));
            // Justo después (empieza a las 12:00) -> NO solapa
            assertFalse(evento.solapaCon(LocalTime.of(12, 0), LocalTime.of(14, 0)));
        }

        @Test
        @DisplayName("equals, hashCode y toString basados en id")
        void equalsYHashCode() {
            // Preparar
            EventoAgendaMedico e1 = new EventoAgendaMedico("EV-1", "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "A");
            EventoAgendaMedico e2 = new EventoAgendaMedico("EV-1", "MED-2", hoy, LocalTime.of(11, 0), LocalTime.of(12, 0), TipoEvento.GUARDIA, "B");
            EventoAgendaMedico e3 = new EventoAgendaMedico("EV-2", "MED-1", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "A");

            // Comprobar
            assertEquals(e1, e2);
            assertNotEquals(e1, e3);
            assertEquals(e1.hashCode(), e2.hashCode());
            assertTrue(e1.toString().contains("EV-1"));
        }
    }
}

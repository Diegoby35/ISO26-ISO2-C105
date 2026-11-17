package es.uclm.esi.iso2.servidor.agenda;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/** Tests de la entidad compartida AgendaRealizacion (CU16, D-14). */
@DisplayName("CU16 - Agenda de realización")
class AgendaRealizacionTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 11, 20);
    private static final LocalTime NUEVE = LocalTime.of(9, 0);
    private static final LocalTime DIEZ = LocalTime.of(10, 0);

    private AgendaRealizacion agenda;

    private static AgendaRealizacion crear(String id, String sala, Modalidad modalidad, String medico,
                                           LocalTime fin, int minutos) {
        return new AgendaRealizacion(id, sala, modalidad, medico, FECHA, NUEVE, fin, minutos);
    }

    @BeforeEach
    void setUp() {
        agenda = crear("AG-1", "SALA-1", Modalidad.RADIOGRAFIA, "MED-1", DIEZ, 15);
    }

    @Nested
    @DisplayName("División de la jornada en huecos")
    class Huecos {

        @Test
        @DisplayName("CE: divide la jornada en huecos de la duración indicada")
        void divideLaJornada() {
            // Ejecutar
            List<LocalTime> horas = agenda.horasDeHueco();
            // Comprobar
            assertEquals(List.of(NUEVE, LocalTime.of(9, 15), LocalTime.of(9, 30), LocalTime.of(9, 45)), horas);
        }

        @Test
        @DisplayName("VL: un hueco incompleto al final de la jornada no se ofrece")
        void huecoIncompleto() {
            // Preparar
            AgendaRealizacion corta = crear("AG-2", "SALA-1", Modalidad.TAC, "MED-1", LocalTime.of(10, 10), 30);
            // Ejecutar
            List<LocalTime> horas = corta.horasDeHueco();
            // Comprobar
            assertEquals(List.of(NUEVE, LocalTime.of(9, 30)), horas);
        }

        @Test
        @DisplayName("VL: una jornada justa para un solo hueco tiene un hueco")
        void unSoloHueco() {
            // Preparar
            AgendaRealizacion justa = crear("AG-3", "SALA-1", Modalidad.TAC, "MED-1", LocalTime.of(9, 15), 15);
            // Ejecutar y comprobar
            assertEquals(List.of(NUEVE), justa.horasDeHueco());
        }

        @Test
        @DisplayName("VL y ERR: solo son horas de hueco los inicios de hueco dentro de la jornada")
        void horasDeHueco() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(agenda.esHoraDeHueco(NUEVE)),
                    () -> assertTrue(agenda.esHoraDeHueco(LocalTime.of(9, 45))),
                    () -> assertFalse(agenda.esHoraDeHueco(LocalTime.of(8, 45))),
                    () -> assertFalse(agenda.esHoraDeHueco(LocalTime.of(9, 10))),
                    () -> assertFalse(agenda.esHoraDeHueco(DIEZ)),
                    () -> assertFalse(agenda.esHoraDeHueco(null)));
        }

        @Test
        @DisplayName("Calcula la fecha y hora de un hueco")
        void fechaHora() {
            // Ejecutar y comprobar
            assertEquals(LocalDateTime.of(FECHA, NUEVE), agenda.fechaHora(NUEVE));
        }
    }

    @Nested
    @DisplayName("Bloqueo y desbloqueo de huecos")
    class Bloqueos {

        @Test
        @DisplayName("CE: bloquear guarda el motivo sin espacios y desbloquear lo borra")
        void bloquearYDesbloquear() {
            // Ejecutar
            agenda.bloquear(NUEVE, "  Urgencias  ");
            // Comprobar
            assertAll(
                    () -> assertTrue(agenda.estaBloqueado(NUEVE)),
                    () -> assertEquals("Urgencias", agenda.motivoBloqueo(NUEVE)),
                    () -> assertEquals(1, agenda.bloqueos().size()));
            // Ejecutar
            agenda.desbloquear(NUEVE);
            // Comprobar
            assertAll(
                    () -> assertFalse(agenda.estaBloqueado(NUEVE)),
                    () -> assertNull(agenda.motivoBloqueo(NUEVE)));
        }

        @Test
        @DisplayName("ERR: no se bloquea dos veces el mismo hueco ni se desbloquea uno libre")
        void transicionesInvalidas() {
            // Preparar
            agenda.bloquear(NUEVE, "Mantenimiento");
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> agenda.bloquear(NUEVE, "Otra vez")),
                    () -> assertThrows(IllegalStateException.class, () -> agenda.desbloquear(LocalTime.of(9, 15))));
        }

        @Test
        @DisplayName("ERR: el motivo es obligatorio y la hora debe ser de un hueco")
        void validaciones() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> agenda.bloquear(NUEVE, " ")),
                    () -> assertThrows(IllegalArgumentException.class, () -> agenda.bloquear(NUEVE, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> agenda.bloquear(LocalTime.of(9, 5), "x")),
                    () -> assertThrows(IllegalArgumentException.class, () -> agenda.desbloquear(LocalTime.of(11, 0))));
        }

        @Test
        @DisplayName("ERR: la lista de bloqueos no se puede modificar desde fuera")
        void bloqueosInmutables() {
            // Ejecutar y comprobar
            assertThrows(UnsupportedOperationException.class, () -> agenda.bloqueos().put(NUEVE, "x"));
        }
    }

    @Nested
    @DisplayName("Ciclo de vida")
    class CicloDeVida {

        @Test
        @DisplayName("Una agenda nace DISPONIBLE")
        void naceDisponible() {
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoAgenda.DISPONIBLE, agenda.getEstado()),
                    () -> assertFalse(agenda.estaRealizada()));
        }

        @Test
        @DisplayName("ERR: una agenda realizada no admite cambios ni volver a realizarse")
        void realizadaNoSeModifica() {
            // Ejecutar
            agenda.marcarRealizada();
            // Comprobar
            assertAll(
                    () -> assertTrue(agenda.estaRealizada()),
                    () -> assertEquals(EstadoAgenda.REALIZADA, agenda.getEstado()),
                    () -> assertThrows(IllegalStateException.class, () -> agenda.bloquear(NUEVE, "x")),
                    () -> assertThrows(IllegalStateException.class, () -> agenda.desbloquear(NUEVE)),
                    () -> assertThrows(IllegalStateException.class, agenda::marcarRealizada));
        }
    }

    @Nested
    @DisplayName("Construcción e identidad")
    class Construccion {

        @Test
        @DisplayName("ERR: rechaza datos obligatorios vacíos o nulos y duraciones no válidas")
        void validacionesDelConstructor() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> crear(" ", "S", Modalidad.TAC, "M", DIEZ, 15)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> crear("A", null, Modalidad.TAC, "M", DIEZ, 15)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> crear("A", "S", Modalidad.TAC, "", DIEZ, 15)),
                    () -> assertThrows(NullPointerException.class,
                            () -> crear("A", "S", null, "M", DIEZ, 15)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new AgendaRealizacion("A", "S", Modalidad.TAC, "M", null, NUEVE, DIEZ, 15)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new AgendaRealizacion("A", "S", Modalidad.TAC, "M", FECHA, null, DIEZ, 15)),
                    () -> assertThrows(NullPointerException.class,
                            () -> crear("A", "S", Modalidad.TAC, "M", null, 15)));
        }

        @Test
        @DisplayName("VL: la duración del hueco debe ser mayor que cero y caber en la jornada")
        void duracionLimite() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> crear("A", "S", Modalidad.TAC, "M", DIEZ, 0)),
                    () -> assertThrows(IllegalArgumentException.class, () -> crear("A", "S", Modalidad.TAC, "M", DIEZ, -15)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> crear("A", "S", Modalidad.TAC, "M", LocalTime.of(9, 10), 15)),
                    () -> assertEquals(1, crear("A", "S", Modalidad.TAC, "M", DIEZ, 60).horasDeHueco().size()));
        }

        @Test
        @DisplayName("Expone sus datos sin espacios sobrantes")
        void getters() {
            // Preparar
            AgendaRealizacion conEspacios = crear(" AG-9 ", " SALA-9 ", Modalidad.ECOGRAFIA, " MED-9 ", DIEZ, 20);
            // Comprobar
            assertAll(
                    () -> assertEquals("AG-9", conEspacios.getId()),
                    () -> assertEquals("SALA-9", conEspacios.getIdSalaOEquipo()),
                    () -> assertEquals(Modalidad.ECOGRAFIA, conEspacios.getModalidad()),
                    () -> assertEquals("MED-9", conEspacios.getIdMedicoResponsable()),
                    () -> assertEquals(FECHA, conEspacios.getFecha()),
                    () -> assertEquals(NUEVE, conEspacios.getHoraInicio()),
                    () -> assertEquals(DIEZ, conEspacios.getHoraFin()),
                    () -> assertEquals(20, conEspacios.getMinutosPorHueco()));
        }

        @Test
        @DisplayName("Dos agendas son iguales si tienen el mismo identificador")
        void igualdadPorIdentificador() {
            // Preparar
            AgendaRealizacion misma = crear("AG-1", "OTRA", Modalidad.TAC, "MED-2", LocalTime.of(12, 0), 30);
            // Comprobar
            assertAll(
                    () -> assertEquals(agenda, misma),
                    () -> assertEquals(agenda.hashCode(), misma.hashCode()),
                    () -> assertTrue(agenda.equals(agenda)),
                    () -> assertFalse(agenda.equals(null)),
                    () -> assertFalse(agenda.equals("AG-1")));
        }
    }
}

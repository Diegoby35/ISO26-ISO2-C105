package es.uclm.esi.iso2.servidor.medico.agendas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.EstadoHueco;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;

/**
 * Tests unitarios del CU16 - Gestión de agendas de realización disponibles (issues #53 y #108).
 * Solo JUnit Jupiter: las dependencias se sustituyen por dobles escritos a mano y repositorios en memoria.
 * Los casos se agrupan por criterio de aceptación (CA) y aplican clases de equivalencia (CE),
 * valores límite (VL) y conjetura de errores (ERR). El listado con filtros es del CU17 (D-16).
 */
@DisplayName("CU16 - Gestión de agendas de realización disponibles")
class GestionAgendasServiceTest {

    // ---------- Datos de prueba (ficticios, D-08) ----------
    private static final String MEDICO = "MED-1";
    private static final String OTRO_MEDICO = "MED-2";
    private static final String NO_MEDICO = "ADM-1";

    private static final LocalDate HOY = LocalDate.of(2026, 11, 16);
    private static final LocalDate MANANA = HOY.plusDays(1);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private static final LocalTime NUEVE = LocalTime.of(9, 0);
    private static final LocalTime NUEVE_Y_CUARTO = LocalTime.of(9, 15);
    private static final LocalTime NUEVE_Y_MEDIA = LocalTime.of(9, 30);
    private static final LocalTime NUEVE_Y_TRES_CUARTOS = LocalTime.of(9, 45);

    /** Espía: repositorio en memoria real que además cuenta las llamadas a guardar(). */
    private static final class RepositorioEspia extends AgendaRepositoryEnMemoria {
        int vecesGuardado = 0;

        @Override
        public void guardar(AgendaRealizacion agenda) {
            vecesGuardado++;
            super.guardar(agenda);
        }
    }

    private final IControlAccesoMedico controlAcceso = Set.of(MEDICO, OTRO_MEDICO)::contains;

    private RepositorioEspia agendas;
    private CitaRepositoryEnMemoria citas;
    private IGestionAgendasService service;
    private AgendaRealizacion agendaPropia;

    private static AgendaRealizacion agenda(String id, String sala, Modalidad modalidad, String medico, LocalDate fecha) {
        return new AgendaRealizacion(id, sala, modalidad, medico, fecha, NUEVE, LocalTime.of(10, 0), 15);
    }

    private static DatosHueco hueco(String idAgenda, LocalTime hora, String motivo) {
        return new DatosHueco(idAgenda, hora, motivo);
    }

    private static EstadoHueco estadoDe(ResultadoAgenda resultado, LocalTime hora) {
        return resultado.huecos().stream().filter(h -> h.inicio().equals(hora)).findFirst().orElseThrow().estado();
    }

    @BeforeEach
    void setUp() {
        agendas = new RepositorioEspia();
        citas = new CitaRepositoryEnMemoria();
        agendaPropia = agenda("AG-1", "SALA-1", Modalidad.RADIOGRAFIA, MEDICO, MANANA);
        AgendaRealizacion realizada = agenda("AG-REALIZADA", "SALA-1", Modalidad.RADIOGRAFIA, MEDICO, MANANA.plusDays(1));
        realizada.marcarRealizada();
        agendas.guardar(agendaPropia);
        agendas.guardar(agenda("AG-AJENA", "TAC-1", Modalidad.TAC, OTRO_MEDICO, MANANA));
        agendas.guardar(agenda("AG-AYER", "SALA-1", Modalidad.RADIOGRAFIA, MEDICO, HOY.minusDays(1)));
        agendas.guardar(agenda("AG-HOY", "ECO-1", Modalidad.ECOGRAFIA, MEDICO, HOY));
        agendas.guardar(realizada);
        // Cita activa a las 9:30 y cita cancelada a las 9:45 en la sala de la agenda propia
        citas.guardar(new Cita("C-1", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", MANANA.atTime(NUEVE_Y_MEDIA)));
        citas.guardar(new Cita("C-2", "PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                MANANA.atTime(NUEVE_Y_TRES_CUARTOS), EstadoCita.CANCELADA));
        agendas.vecesGuardado = 0;
        service = new GestionAgendasServiceImpl(controlAcceso, agendas, citas, RELOJ);
    }

    @Nested
    @DisplayName("CA1 - Un médico autorizado gestiona las agendas que aún no se han realizado")
    class GestionPorElResponsable {

        @Test
        @DisplayName("CE válida: el responsable bloquea un hueco libre y se guarda con su motivo")
        void bloqueaHuecoLibre() {
            // Preparar
            DatosHueco datos = hueco("AG-1", NUEVE, "Reservado para urgencias");
            // Ejecutar
            ResultadoAgenda resultado = service.bloquearHueco(MEDICO, datos);
            // Comprobar
            HuecoAgenda primero = resultado.huecos().get(0);
            assertAll(
                    () -> assertEquals(EstadoHueco.BLOQUEADO, primero.estado()),
                    () -> assertEquals("Reservado para urgencias", primero.motivoBloqueo()),
                    () -> assertEquals(NUEVE_Y_CUARTO, primero.fin()),
                    () -> assertTrue(agendaPropia.estaBloqueado(NUEVE)),
                    () -> assertEquals(1, agendas.vecesGuardado));
        }

        @Test
        @DisplayName("CE válida: el responsable desbloquea un hueco bloqueado y vuelve a quedar libre")
        void desbloqueaHuecoBloqueado() {
            // Preparar
            service.bloquearHueco(MEDICO, hueco("AG-1", NUEVE, "Mantenimiento"));
            // Ejecutar
            ResultadoAgenda resultado = service.desbloquearHueco(MEDICO, hueco("AG-1", NUEVE, null));
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoHueco.LIBRE, estadoDe(resultado, NUEVE)),
                    () -> assertEquals("", resultado.huecos().get(0).motivoBloqueo()),
                    () -> assertEquals(2, agendas.vecesGuardado));
        }

        @Test
        @DisplayName("VL: se puede gestionar el último hueco de la jornada (9:45-10:00)")
        void ultimoHuecoDeLaJornada() {
            // Preparar
            DatosHueco datos = hueco("AG-1", NUEVE_Y_TRES_CUARTOS, "Avería");
            // Ejecutar
            ResultadoAgenda resultado = service.bloquearHueco(MEDICO, datos);
            // Comprobar
            assertEquals(EstadoHueco.BLOQUEADO, estadoDe(resultado, NUEVE_Y_TRES_CUARTOS));
        }

        @Test
        @DisplayName("VL: se puede gestionar la agenda de hoy")
        void agendaDeHoy() {
            // Preparar
            DatosHueco datos = hueco("AG-HOY", NUEVE, "Avería");
            // Ejecutar
            ResultadoAgenda resultado = service.bloquearHueco(MEDICO, datos);
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoHueco.BLOQUEADO, estadoDe(resultado, NUEVE)),
                    () -> assertTrue(resultado.gestionable()));
        }
    }

    @Nested
    @DisplayName("CA2 - Se opera sobre la disponibilidad según el estado y la planificación vigente")
    class DisponibilidadYPlanificacion {

        @Test
        @DisplayName("El detalle marca como ocupados los huecos con cita activa; las canceladas no ocupan")
        void huecosOcupadosPorCitas() {
            // Preparar: cita activa a las 9:30 y cancelada a las 9:45 (setUp)
            // Ejecutar
            ResultadoAgenda resultado = service.consultarAgenda(MEDICO, "AG-1");
            // Comprobar
            assertAll(
                    () -> assertEquals(4, resultado.huecos().size()),
                    () -> assertEquals(EstadoHueco.OCUPADO, estadoDe(resultado, NUEVE_Y_MEDIA)),
                    () -> assertEquals(EstadoHueco.LIBRE, estadoDe(resultado, NUEVE_Y_TRES_CUARTOS)),
                    () -> assertEquals(3, resultado.huecosLibres()),
                    () -> assertTrue(resultado.gestionable()));
        }

        @Test
        @DisplayName("ERR: no se bloquea un hueco que ya tiene una cita programada (conflicto)")
        void noSeBloqueaHuecoOcupado() {
            // Preparar
            DatosHueco datos = hueco("AG-1", NUEVE_Y_MEDIA, "Urgencias");
            // Ejecutar
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> service.bloquearHueco(MEDICO, datos));
            // Comprobar
            assertAll(
                    () -> assertTrue(e.getMessage().contains("cita")),
                    () -> assertFalse(agendaPropia.estaBloqueado(NUEVE_Y_MEDIA)),
                    () -> assertEquals(0, agendas.vecesGuardado));
        }

        @Test
        @DisplayName("ERR: no se bloquea dos veces el mismo hueco ni se desbloquea uno libre")
        void transicionesInvalidasDelHueco() {
            // Preparar
            service.bloquearHueco(MEDICO, hueco("AG-1", NUEVE, "Urgencias"));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class,
                            () -> service.bloquearHueco(MEDICO, hueco("AG-1", NUEVE, "Otra vez"))),
                    () -> assertThrows(IllegalStateException.class,
                            () -> service.desbloquearHueco(MEDICO, hueco("AG-1", NUEVE_Y_CUARTO, null))),
                    () -> assertEquals(1, agendas.vecesGuardado));
        }

        @Test
        @DisplayName("ERR: datos nulos, vacíos o que no corresponden a la agenda se rechazan sin guardar")
        void datosIncorrectos() {
            // Preparar: agenda AG-1 con huecos de 15 minutos de 9:00 a 10:00
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> service.bloquearHueco(MEDICO, null)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.bloquearHueco(MEDICO, hueco("AG-1", null, "x"))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.bloquearHueco(MEDICO, hueco("AG-1", NUEVE, " "))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.bloquearHueco(MEDICO, hueco(" ", NUEVE, "x"))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.bloquearHueco(MEDICO, hueco("AG-99", NUEVE, "x"))),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.consultarAgenda(MEDICO, null)),
                    () -> assertEquals(0, agendas.vecesGuardado));
        }

        @Test
        @DisplayName("VL: horas fuera de la jornada o que no son inicio de hueco se rechazan")
        void horasLimite() {
            // Preparar: la jornada va de 9:00 a 10:00
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.bloquearHueco(MEDICO, hueco("AG-1", LocalTime.of(8, 45), "x"))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.bloquearHueco(MEDICO, hueco("AG-1", LocalTime.of(9, 10), "x"))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.bloquearHueco(MEDICO, hueco("AG-1", LocalTime.of(10, 0), "x"))));
        }
    }

    @Nested
    @DisplayName("CA3 - Las acciones solo se aplican a agendas todavía no realizadas")
    class AgendasNoRealizadas {

        @Test
        @DisplayName("ERR: una agenda realizada no se consulta como disponible ni se modifica")
        void agendaRealizada() {
            // Preparar: AG-REALIZADA está marcada como realizada (setUp)
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> service.consultarAgenda(MEDICO, "AG-REALIZADA")),
                    () -> assertThrows(IllegalStateException.class,
                            () -> service.bloquearHueco(MEDICO, hueco("AG-REALIZADA", NUEVE, "x"))),
                    () -> assertThrows(IllegalStateException.class,
                            () -> service.desbloquearHueco(MEDICO, hueco("AG-REALIZADA", NUEVE, null))),
                    () -> assertEquals(0, agendas.vecesGuardado));
        }

        @Test
        @DisplayName("VL: una agenda de ayer no se puede modificar ni es gestionable")
        void agendaDeAyer() {
            // Preparar: AG-AYER es del día anterior al reloj fijo
            // Ejecutar
            ResultadoAgenda resultado = service.consultarAgenda(MEDICO, "AG-AYER");
            // Comprobar
            assertAll(
                    () -> assertFalse(resultado.gestionable()),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.bloquearHueco(MEDICO, hueco("AG-AYER", NUEVE, "x"))),
                    () -> assertEquals(0, agendas.vecesGuardado));
        }
    }

    @Nested
    @DisplayName("CA4 - Sin permisos no se altera la planificación de agendas ajenas")
    class Permisos {

        @Test
        @DisplayName("ERR: un usuario que no es médico, nulo o vacío no puede consultar ni gestionar")
        void usuarioSinPermisosDeMedico() {
            // Preparar
            DatosHueco datos = hueco("AG-1", NUEVE, "x");
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> service.consultarAgenda(NO_MEDICO, "AG-1")),
                    () -> assertThrows(SecurityException.class, () -> service.consultarAgenda(null, "AG-1")),
                    () -> assertThrows(SecurityException.class, () -> service.consultarAgenda(" ", "AG-1")),
                    () -> assertThrows(SecurityException.class, () -> service.bloquearHueco(NO_MEDICO, datos)),
                    () -> assertThrows(SecurityException.class, () -> service.desbloquearHueco(NO_MEDICO, datos)),
                    () -> assertEquals(0, agendas.vecesGuardado));
        }

        @Test
        @DisplayName("CE: un médico puede consultar una agenda ajena, pero no modificarla")
        void medicoNoModificaAgendaAjena() {
            // Preparar
            DatosHueco datosAjena = hueco("AG-AJENA", NUEVE, "x");
            // Ejecutar
            ResultadoAgenda ajena = service.consultarAgenda(MEDICO, "AG-AJENA");
            // Comprobar
            assertAll(
                    () -> assertFalse(ajena.gestionable()),
                    () -> assertThrows(SecurityException.class, () -> service.bloquearHueco(MEDICO, datosAjena)),
                    () -> assertThrows(SecurityException.class,
                            () -> service.desbloquearHueco(OTRO_MEDICO, hueco("AG-1", NUEVE, null))),
                    () -> assertEquals(0, agendas.vecesGuardado));
        }

        @Test
        @DisplayName("ERR: los permisos se comprueban antes que los datos (no se revela si la agenda existe)")
        void permisosAntesQueDatos() {
            // Preparar
            DatosHueco datosInexistentes = hueco("AG-99", null, null);
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> service.bloquearHueco(NO_MEDICO, datosInexistentes));
        }
    }

    @Nested
    @DisplayName("Construcción y resultado")
    class ConstruccionYResultado {

        @Test
        @DisplayName("ERR: el constructor exige todas las dependencias")
        void constructorExigeDependencias() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> new GestionAgendasServiceImpl(null, agendas, citas, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new GestionAgendasServiceImpl(controlAcceso, null, citas, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new GestionAgendasServiceImpl(controlAcceso, agendas, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new GestionAgendasServiceImpl(controlAcceso, agendas, citas, null)));
        }

        @Test
        @DisplayName("El resultado no se puede modificar desde fuera y no lleva datos de pacientes")
        void resultadoInmutable() {
            // Ejecutar
            ResultadoAgenda resultado = service.consultarAgenda(MEDICO, "AG-1");
            // Comprobar
            assertAll(
                    () -> assertThrows(UnsupportedOperationException.class, () -> resultado.huecos().clear()),
                    () -> assertFalse(resultado.toString().contains("PAC-")));
        }
    }
}

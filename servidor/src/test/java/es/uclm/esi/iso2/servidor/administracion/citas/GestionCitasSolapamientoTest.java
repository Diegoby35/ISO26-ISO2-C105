package es.uclm.esi.iso2.servidor.administracion.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.ParametrosCitacionEnMemoria;

/**
 * Tests de la citación del CU25 con franjas de 15 minutos (D-26): programar y reprogramar rechazan una
 * cita que empieza a menos de 15 minutos de otra del mismo paciente, doctor o sala. Van aparte de los
 * tests del CU25 para no tocarlos. "Ahora" es el lunes 23/11/2026 a las 7:00 y las citas son del martes.
 */
@DisplayName("CU25 (D-26) - Programar y reprogramar con franjas de 15 minutos")
class GestionCitasSolapamientoTest {

    private static final String ADMINISTRATIVO = "ADMVO-1";
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 23).atTime(7, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final LocalDateTime DIEZ = LocalDate.of(2026, 11, 24).atTime(10, 0);

    private CitaRepositoryEnMemoria citas;
    private IGestionCitasAdminService service;

    @BeforeEach
    void preparar() {
        citas = new CitaRepositoryEnMemoria();
        service = new GestionCitasAdminServiceImpl(citas, Set.of(ADMINISTRATIVO)::contains, RELOJ,
                new ParametrosCitacionEnMemoria(HorarioCitacion.deEjemplo()));
        service.programarCita(ADMINISTRATIVO, prueba("PAC-1", "SALA-RX-1", DIEZ));
    }

    private static DatosCrearCita prueba(String paciente, String sala, LocalDateTime fechaHora) {
        return new DatosCrearCita(paciente, TipoCita.PRUEBA_DIAGNOSTICA, null, sala, fechaHora);
    }

    private static DatosCrearCita consulta(String paciente, String doctor, LocalDateTime fechaHora) {
        return new DatosCrearCita(paciente, TipoCita.CONSULTA, doctor, null, fechaHora);
    }

    @Nested
    @DisplayName("Programar")
    class Programar {

        @Test
        @DisplayName("G01 - (VL) La misma sala a las 10:14 se rechaza con su mensaje; a las 10:15 se programa")
        void sala() {
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> service.programarCita(ADMINISTRATIVO, prueba("PAC-2", "SALA-RX-1", DIEZ.plusMinutes(14))));
            ResultadoCita siguiente = service.programarCita(ADMINISTRATIVO, prueba("PAC-2", "SALA-RX-1", DIEZ.plusMinutes(15)));
            // Comprobar
            assertAll(
                    () -> assertEquals("La sala o equipo ya se encuentra ocupada en ese horario", error.getMessage()),
                    () -> assertEquals(EstadoCita.PROGRAMADA, siguiente.getEstado()));
        }

        @Test
        @DisplayName("G02 - (VL) El mismo paciente a las 9:46 en otra sala se rechaza; a las 9:45 se programa")
        void paciente() {
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> service.programarCita(ADMINISTRATIVO, prueba("PAC-1", "SALA-RX-2", DIEZ.minusMinutes(14))));
            ResultadoCita anterior = service.programarCita(ADMINISTRATIVO, prueba("PAC-1", "SALA-RX-2", DIEZ.minusMinutes(15)));
            // Comprobar
            assertAll(
                    () -> assertEquals("El paciente ya tiene una cita activa asignada en ese horario", error.getMessage()),
                    () -> assertEquals(EstadoCita.PROGRAMADA, anterior.getEstado()));
        }

        @Test
        @DisplayName("G03 - (VL) El mismo doctor a las 11:10 se rechaza con su mensaje; a las 11:15 se programa")
        void doctor() {
            // Preparar
            LocalDateTime once = DIEZ.plusHours(1);
            service.programarCita(ADMINISTRATIVO, consulta("PAC-3", "MED-1", once));
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> service.programarCita(ADMINISTRATIVO, consulta("PAC-4", "MED-1", once.plusMinutes(10))));
            ResultadoCita siguiente = service.programarCita(ADMINISTRATIVO, consulta("PAC-4", "MED-1", once.plusMinutes(15)));
            // Comprobar
            assertAll(
                    () -> assertEquals("El doctor ya tiene una cita activa asignada en ese horario", error.getMessage()),
                    () -> assertEquals(EstadoCita.PROGRAMADA, siguiente.getEstado()));
        }

        @Test
        @DisplayName("G04 - La solicitud de prueba indicada al programar se guarda en la cita")
        void guardaLaSolicitud() {
            // Ejecutar
            ResultadoCita resultado = service.programarCita(ADMINISTRATIVO, new DatosCrearCita("PAC-5",
                    TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-3", DIEZ, "SOL-9"));
            // Comprobar
            assertEquals("SOL-9", citas.buscarPorId(resultado.getIdCita()).orElseThrow().getIdSolicitud());
        }
    }

    @Nested
    @DisplayName("Reprogramar")
    class Reprogramar {

        @Test
        @DisplayName("G05 - (VL) Mover otra cita a las 10:05 de la misma sala se rechaza; a las 10:15, no")
        void reprogramarContraOtra() {
            // Preparar
            String otra = service.programarCita(ADMINISTRATIVO, prueba("PAC-2", "SALA-RX-1", DIEZ.plusHours(2))).getIdCita();
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> service.reprogramarCita(ADMINISTRATIVO, otra, DIEZ.plusMinutes(5)));
            ResultadoCita movida = service.reprogramarCita(ADMINISTRATIVO, otra, DIEZ.plusMinutes(15));
            // Comprobar
            assertAll(
                    () -> assertEquals("La sala o equipo ya se encuentra ocupada en el nuevo horario seleccionado",
                            error.getMessage()),
                    () -> assertEquals(EstadoCita.REPROGRAMADA, movida.getEstado()));
        }

        @Test
        @DisplayName("G06 - Mover una cita unos minutos dentro de su propia franja no choca consigo misma")
        void reprogramarDentroDeSuFranja() {
            // Preparar
            String propia = citas.buscarPorSalaOEquipo("SALA-RX-1").get(0).getId();
            // Ejecutar
            ResultadoCita movida = service.reprogramarCita(ADMINISTRATIVO, propia, DIEZ.plusMinutes(5));
            // Comprobar
            assertEquals(DIEZ.plusMinutes(5), movida.getFechaHora());
        }
    }

    @Nested
    @DisplayName("Repositorios que solo saben comparar la hora exacta")
    class InterfazPorDefecto {

        /** Doble escrito a mano: solo implementa las comprobaciones de 3 parámetros (instante exacto). */
        private final ICitaRepository exacto = new ICitaRepository() {
            private final CitaRepositoryEnMemoria dentro = new CitaRepositoryEnMemoria();

            @Override
            public Cita guardar(Cita cita) {
                return dentro.guardar(cita);
            }

            @Override
            public Optional<Cita> buscarPorId(String idCita) {
                return dentro.buscarPorId(idCita);
            }

            @Override
            public List<Cita> buscarPorPaciente(String idPaciente) {
                return dentro.buscarPorPaciente(idPaciente);
            }

            @Override
            public List<Cita> buscarPorDoctor(String idDoctor) {
                return dentro.buscarPorDoctor(idDoctor);
            }

            @Override
            public List<Cita> buscarPorSalaOEquipo(String idSalaOEquipo) {
                return dentro.buscarPorSalaOEquipo(idSalaOEquipo);
            }

            @Override
            public boolean existeConflictoDoctor(String idDoctor, LocalDateTime fechaHora, String idCitaExcluir) {
                return dentro.buscarPorDoctor(idDoctor).stream().anyMatch(c -> c.getFechaHora().equals(fechaHora));
            }

            @Override
            public boolean existeConflictoPaciente(String idPaciente, LocalDateTime fechaHora, String idCitaExcluir) {
                return dentro.buscarPorPaciente(idPaciente).stream().anyMatch(c -> c.getFechaHora().equals(fechaHora));
            }

            @Override
            public boolean existeConflictoSala(String idSalaOEquipo, LocalDateTime fechaHora, String idCitaExcluir) {
                return dentro.buscarPorSalaOEquipo(idSalaOEquipo).stream().anyMatch(c -> c.getFechaHora().equals(fechaHora));
            }

            @Override
            public List<Cita> obtenerTodas() {
                return dentro.obtenerTodas();
            }

            @Override
            public void limpiar() {
                dentro.limpiar();
            }
        };

        @Test
        @DisplayName("G07 - Las comprobaciones con duración delegan en las de 3 parámetros (compatibilidad con el CU16)")
        void delegaEnLasDeTresParametros() {
            // Preparar
            exacto.guardar(new Cita("C-1", "PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", DIEZ));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(exacto.existeConflictoSala("SALA-1", DIEZ, 15, null)),
                    () -> assertTrue(exacto.existeConflictoDoctor("DOC-1", DIEZ, 15, null)),
                    () -> assertTrue(exacto.existeConflictoPaciente("PAC-1", DIEZ, 15, null)),
                    () -> assertFalse(exacto.existeConflictoSala("SALA-1", DIEZ.plusMinutes(5), 15, null)));
        }
    }
}

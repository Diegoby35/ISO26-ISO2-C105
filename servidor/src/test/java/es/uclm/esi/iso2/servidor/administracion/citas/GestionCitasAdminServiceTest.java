package es.uclm.esi.iso2.servidor.administracion.citas;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@DisplayName("Pruebas unitarias de GestionCitasAdminServiceImpl (CU25)")
class GestionCitasAdminServiceTest {

    private ICitaRepository citaRepository;
    private IControlAccesoAdministrativo controlAcceso;
    private Clock fixedClock;
    private GestionCitasAdminServiceImpl service;

    private final String ADMIN_VALIDO = "admin-carmen";
    private final String USUARIO_NO_ADMIN = "medico-pepe";
    private LocalDateTime fechaFuturaBase;

    @BeforeEach
    void setUp() {
        // Preparar
        citaRepository = new CitaRepositoryEnMemoria();

        // Control de acceso simulado con comportamiento explícito
        controlAcceso = idUsuario -> ADMIN_VALIDO.equals(idUsuario);

        // Reloj fijo fijado en 2026-11-14T10:00:00Z
        Instant instant = Instant.parse("2026-11-14T10:00:00Z");
        fixedClock = Clock.fixed(instant, ZoneId.of("UTC"));

        service = new GestionCitasAdminServiceImpl(citaRepository, controlAcceso, fixedClock);
        fechaFuturaBase = LocalDateTime.now(fixedClock).plusDays(5);
    }

    @Nested
    @DisplayName("Criterio CA4: Control de acceso para personal administrativo")
    class ControlAccesoTest {

        @Test
        @DisplayName("Usuario no administrativo es rechazado con SecurityException al programar")
        void noAdminNoPuedeProgramar() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-01", fechaFuturaBase);

            // Ejecutar y Comprobar
            assertThrows(SecurityException.class, () ->
                    service.programarCita(USUARIO_NO_ADMIN, datos)
            );
        }

        @Test
        @DisplayName("Usuario no administrativo es rechazado al reprogramar")
        void noAdminNoPuedeReprogramar() {
            // Preparar y Ejecutar y Comprobar
            assertThrows(SecurityException.class, () ->
                    service.reprogramarCita(USUARIO_NO_ADMIN, "CITA-X", fechaFuturaBase.plusDays(1))
            );
        }

        @Test
        @DisplayName("Usuario no administrativo es rechazado al marcar cita realizada")
        void noAdminNoPuedeMarcarRealizada() {
            // Preparar y Ejecutar y Comprobar
            assertThrows(SecurityException.class, () ->
                    service.marcarCitaRealizada(USUARIO_NO_ADMIN, "CITA-X")
            );
        }

        @Test
        @DisplayName("Administrador autorizado accede correctamente a las operaciones")
        void adminAutorizadoTieneAcceso() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-01", fechaFuturaBase);

            // Ejecutar
            ResultadoCita resultado = service.programarCita(ADMIN_VALIDO, datos);

            // Comprobar
            assertNotNull(resultado.getIdCita());
        }
    }

    @Nested
    @DisplayName("Criterio CA1: Variación de campos según el tipo de cita")
    class VariacionCamposTipoCitaTest {

        @Test
        @DisplayName("Consulta médica con doctor asignado se programa exitosamente")
        void consultaConDoctorExitoso() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-20", TipoCita.CONSULTA, "DOC-CARDIOLOGIA", "CONS-101", fechaFuturaBase);

            // Ejecutar
            ResultadoCita resultado = service.programarCita(ADMIN_VALIDO, datos);

            // Comprobar
            assertAll(
                    () -> assertEquals(TipoCita.CONSULTA, resultado.getTipoCita()),
                    () -> assertEquals("DOC-CARDIOLOGIA", resultado.getIdDoctor()),
                    () -> assertEquals(EstadoCita.PROGRAMADA, resultado.getEstado()),
                    () -> assertEquals("PAC-20", resultado.getIdPaciente())
            );
        }

        @Test
        @DisplayName("Consulta médica sin doctor asignado lanza IllegalArgumentException")
        void consultaSinDoctorFalla() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-20", TipoCita.CONSULTA, null, "CONS-101", fechaFuturaBase);

            // Ejecutar y Comprobar
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    service.programarCita(ADMIN_VALIDO, datos)
            );
            assertTrue(ex.getMessage().contains("doctor"));
        }

        @Test
        @DisplayName("Prueba diagnóstica con sala asignada y sin doctor se programa exitosamente")
        void pruebaDiagnosticaSinDoctorExitoso() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-30", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-TAC-01", fechaFuturaBase);

            // Ejecutar
            ResultadoCita resultado = service.programarCita(ADMIN_VALIDO, datos);

            // Comprobar
            assertAll(
                    () -> assertEquals(TipoCita.PRUEBA_DIAGNOSTICA, resultado.getTipoCita()),
                    () -> assertNull(resultado.getIdDoctor(), "Una prueba diagnóstica no requiere doctor presencial"),
                    () -> assertEquals("SALA-TAC-01", resultado.getIdSalaOEquipo()),
                    () -> assertEquals(EstadoCita.PROGRAMADA, resultado.getEstado())
            );
        }

        @Test
        @DisplayName("Prueba diagnóstica sin sala o equipo lanza IllegalArgumentException")
        void pruebaDiagnosticaSinSalaFalla() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-30", TipoCita.PRUEBA_DIAGNOSTICA, null, "  ", fechaFuturaBase);

            // Ejecutar y Comprobar
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    service.programarCita(ADMIN_VALIDO, datos)
            );
            assertTrue(ex.getMessage().contains("sala o equipo"));
        }
    }

    @Nested
    @DisplayName("Criterio CA3: Reprogramación y restricciones de modificación")
    class ReprogramacionCitasTest {

        @Test
        @DisplayName("Reprogramar cita solo altera fecha y hora manteniendo el resto inmutable")
        void reprogramacionModificaSoloFechaHora() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-50", TipoCita.CONSULTA, "DOC-10", "SALA-A", fechaFuturaBase);
            ResultadoCita original = service.programarCita(ADMIN_VALIDO, datos);
            LocalDateTime nuevaFecha = fechaFuturaBase.plusDays(3).plusHours(2);

            // Ejecutar
            ResultadoCita reprogramada = service.reprogramarCita(ADMIN_VALIDO, original.getIdCita(), nuevaFecha);

            // Comprobar
            assertAll(
                    () -> assertEquals(original.getIdCita(), reprogramada.getIdCita()),
                    () -> assertEquals("PAC-50", reprogramada.getIdPaciente(), "El paciente no debe cambiar"),
                    () -> assertEquals("DOC-10", reprogramada.getIdDoctor(), "El doctor no debe cambiar"),
                    () -> assertEquals(TipoCita.CONSULTA, reprogramada.getTipoCita(), "El tipo de cita no debe cambiar"),
                    () -> assertEquals(nuevaFecha, reprogramada.getFechaHora()),
                    () -> assertEquals(EstadoCita.REPROGRAMADA, reprogramada.getEstado())
            );
        }

        @Test
        @DisplayName("Reprogramar a una fecha en el pasado lanza IllegalArgumentException (valor límite)")
        void reprogramarFechaPasadaFalla() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-51", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-B", fechaFuturaBase);
            ResultadoCita original = service.programarCita(ADMIN_VALIDO, datos);
            LocalDateTime fechaPasada = LocalDateTime.now(fixedClock).minusHours(1);

            // Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () ->
                    service.reprogramarCita(ADMIN_VALIDO, original.getIdCita(), fechaPasada)
            );
        }

        @Test
        @DisplayName("No se permite reprogramar una cita ya REALIZADA")
        void reprogramarCitaRealizadaFalla() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-52", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-B", fechaFuturaBase);
            ResultadoCita original = service.programarCita(ADMIN_VALIDO, datos);
            service.marcarCitaRealizada(ADMIN_VALIDO, original.getIdCita());

            // Ejecutar y Comprobar
            assertThrows(IllegalStateException.class, () ->
                    service.reprogramarCita(ADMIN_VALIDO, original.getIdCita(), fechaFuturaBase.plusDays(2))
            );
        }

        @Test
        @DisplayName("Conflicto de doctor en nueva fecha impide reprogramación")
        void conflictoDoctorImpideReprogramacion() {
            // Preparar
            LocalDateTime fecha1 = fechaFuturaBase;
            LocalDateTime fecha2 = fechaFuturaBase.plusDays(1);

            service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", fecha1));
            ResultadoCita cita2 = service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-2", TipoCita.CONSULTA, "DOC-1", "SALA-2", fecha2));

            // Intentar reprogramar cita2 al mismo horario fecha1 donde el doctor ya está ocupado
            // Ejecutar y Comprobar
            assertThrows(IllegalStateException.class, () ->
                    service.reprogramarCita(ADMIN_VALIDO, cita2.getIdCita(), fecha1)
            );
        }
    }

    @Nested
    @DisplayName("Criterio CA2 y Decisión D-12: Cita realizada y preservación del historial")
    class HistorialYCitaRealizadaTest {

        @Test
        @DisplayName("Marcar cita como realizada actualiza su estado a REALIZADA")
        void marcarComoRealizada() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-70", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO", fechaFuturaBase);
            ResultadoCita creada = service.programarCita(ADMIN_VALIDO, datos);

            // Ejecutar
            ResultadoCita realizada = service.marcarCitaRealizada(ADMIN_VALIDO, creada.getIdCita());

            // Comprobar
            assertEquals(EstadoCita.REALIZADA, realizada.getEstado());
        }

        @Test
        @DisplayName("D-12: Las citas pasadas y cumplidas se preservan y no se eliminan del historial")
        void citaRealizadaPermaneceEnElHistorial() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-71", TipoCita.CONSULTA, "DOC-9", "CONS-3", fechaFuturaBase);
            ResultadoCita creada = service.programarCita(ADMIN_VALIDO, datos);
            service.marcarCitaRealizada(ADMIN_VALIDO, creada.getIdCita());

            // Ejecutar
            List<ResultadoCita> historial = service.consultarHistorialPaciente(ADMIN_VALIDO, "PAC-71");

            // Comprobar
            assertAll(
                    () -> assertEquals(1, historial.size(), "La cita realizada debe permanecer en el historial"),
                    () -> assertEquals(EstadoCita.REALIZADA, historial.get(0).getEstado())
            );
        }
    }

    @Nested
    @DisplayName("Validación de conflictos y solapamientos de agenda")
    class ConflictosAgendaTest {

        @Test
        @DisplayName("Conflicto si el paciente ya tiene otra cita activa a la misma hora")
        void pacienteConCitaSolapadaLanzaExcepcion() {
            // Preparar
            service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-99", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaFuturaBase));

            // Ejecutar y Comprobar
            DatosCrearCita citaSolapada = new DatosCrearCita("PAC-99", TipoCita.CONSULTA, "DOC-5", "SALA-2", fechaFuturaBase);
            assertThrows(IllegalStateException.class, () ->
                    service.programarCita(ADMIN_VALIDO, citaSolapada)
            );
        }

        @Test
        @DisplayName("Conflicto si la sala o equipo ya está ocupada a la misma hora")
        void salaOcupadaLanzaExcepcion() {
            // Preparar
            service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-TAC", fechaFuturaBase));

            // Ejecutar y Comprobar
            DatosCrearCita citaOtraPersonaMismaSala = new DatosCrearCita("PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-TAC", fechaFuturaBase);
            assertThrows(IllegalStateException.class, () ->
                    service.programarCita(ADMIN_VALIDO, citaOtraPersonaMismaSala)
            );
        }
    }

    @Nested
    @DisplayName("Operaciones complementarias: cancelación, consulta y cobertura de límites")
    class OperacionesComplementariasTest {

        @Test
        @DisplayName("Cancelar una cita programada actualiza su estado a CANCELADA")
        void cancelarCitaExitoso() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-80", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaFuturaBase);
            ResultadoCita creada = service.programarCita(ADMIN_VALIDO, datos);

            // Ejecutar
            ResultadoCita cancelada = service.cancelarCita(ADMIN_VALIDO, creada.getIdCita());

            // Comprobar
            assertEquals(EstadoCita.CANCELADA, cancelada.getEstado());
        }

        @Test
        @DisplayName("Consultar cita existente por ID devuelve sus datos")
        void consultarCitaExistente() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-81", TipoCita.CONSULTA, "DOC-1", "SALA-2", fechaFuturaBase);
            ResultadoCita creada = service.programarCita(ADMIN_VALIDO, datos);

            // Ejecutar
            ResultadoCita consultada = service.consultarCita(ADMIN_VALIDO, creada.getIdCita());

            // Comprobar
            assertAll(
                    () -> assertEquals(creada.getIdCita(), consultada.getIdCita()),
                    () -> assertEquals("PAC-81", consultada.getIdPaciente()),
                    () -> assertEquals("DOC-1", consultada.getIdDoctor())
            );
        }

        @Test
        @DisplayName("Validación de datos nulos o vacíos en creación lanza IllegalArgumentException")
        void validacionDatosCreacionLimites() {
            // Preparar y Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () -> service.programarCita(ADMIN_VALIDO, null));
            assertThrows(IllegalArgumentException.class, () -> service.programarCita(ADMIN_VALIDO, new DatosCrearCita(null, TipoCita.CONSULTA, "DOC-1", "SALA-1", fechaFuturaBase)));
            assertThrows(IllegalArgumentException.class, () -> service.programarCita(ADMIN_VALIDO, new DatosCrearCita("   ", TipoCita.CONSULTA, "DOC-1", "SALA-1", fechaFuturaBase)));
            assertThrows(IllegalArgumentException.class, () -> service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", null, "DOC-1", "SALA-1", fechaFuturaBase)));
            assertThrows(IllegalArgumentException.class, () -> service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", null)));
            assertThrows(IllegalArgumentException.class, () -> service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", LocalDateTime.now(fixedClock).minusDays(1))));
        }

        @Test
        @DisplayName("Validación de identificadores inexistentes o inválidos en operaciones")
        void operacionesConIdsInvalidosLanzanExcepcion() {
            // Preparar y Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () -> service.reprogramarCita(ADMIN_VALIDO, null, fechaFuturaBase));
            assertThrows(IllegalArgumentException.class, () -> service.reprogramarCita(ADMIN_VALIDO, "   ", fechaFuturaBase));
            assertThrows(IllegalArgumentException.class, () -> service.reprogramarCita(ADMIN_VALIDO, "CITA-NOEXISTE", fechaFuturaBase));
            assertThrows(IllegalArgumentException.class, () -> service.reprogramarCita(ADMIN_VALIDO, "CITA-1", null));

            assertThrows(IllegalArgumentException.class, () -> service.marcarCitaRealizada(ADMIN_VALIDO, null));
            assertThrows(IllegalArgumentException.class, () -> service.marcarCitaRealizada(ADMIN_VALIDO, "   "));
            assertThrows(IllegalArgumentException.class, () -> service.marcarCitaRealizada(ADMIN_VALIDO, "CITA-NOEXISTE"));

            assertThrows(IllegalArgumentException.class, () -> service.cancelarCita(ADMIN_VALIDO, null));
            assertThrows(IllegalArgumentException.class, () -> service.cancelarCita(ADMIN_VALIDO, "   "));
            assertThrows(IllegalArgumentException.class, () -> service.cancelarCita(ADMIN_VALIDO, "CITA-NOEXISTE"));

            assertThrows(IllegalArgumentException.class, () -> service.consultarCita(ADMIN_VALIDO, null));
            assertThrows(IllegalArgumentException.class, () -> service.consultarCita(ADMIN_VALIDO, "   "));
            assertThrows(IllegalArgumentException.class, () -> service.consultarCita(ADMIN_VALIDO, "CITA-NOEXISTE"));

            assertThrows(IllegalArgumentException.class, () -> service.consultarHistorialPaciente(ADMIN_VALIDO, null));
            assertThrows(IllegalArgumentException.class, () -> service.consultarHistorialPaciente(ADMIN_VALIDO, "   "));
        }

        @Test
        @DisplayName("Constructor con reloj por defecto y resultado nulo con cita nula")
        void constructorPorDefecto() {
            // Preparar
            GestionCitasAdminServiceImpl servicePorDefecto = new GestionCitasAdminServiceImpl(citaRepository, controlAcceso);

            // Comprobar
            assertNotNull(servicePorDefecto);
            assertNull(ResultadoCita.fromCita(null, "mensaje"));
        }
    }
}

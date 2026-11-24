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

    /**
     * La realización la registra el médico en el CU20 (D-20); aquí se simula directamente sobre el
     * repositorio compartido para preparar los casos que parten de una cita realizada.
     */
    private void marcarRealizada(String idCita) {
        Cita cita = citaRepository.buscarPorId(idCita).orElseThrow();
        cita.marcarRealizada();
        citaRepository.guardar(cita);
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
            marcarRealizada(original.getIdCita());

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
        @DisplayName("D-20: una cita programada desde una solicitud guarda el vínculo con ella")
        void programarConSolicitud() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-72", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-TAC",
                    fechaFuturaBase, "SOL-9");

            // Ejecutar
            ResultadoCita creada = service.programarCita(ADMIN_VALIDO, datos);

            // Comprobar
            assertEquals("SOL-9", citaRepository.buscarPorId(creada.getIdCita()).orElseThrow().getIdSolicitud());
        }

        @Test
        @DisplayName("Una cita realizada se consulta con su estado REALIZADA")
        void citaRealizadaSeConsulta() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-70", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO", fechaFuturaBase);
            ResultadoCita creada = service.programarCita(ADMIN_VALIDO, datos);
            marcarRealizada(creada.getIdCita());

            // Ejecutar
            ResultadoCita realizada = service.consultarCita(ADMIN_VALIDO, creada.getIdCita());

            // Comprobar
            assertEquals(EstadoCita.REALIZADA, realizada.getEstado());
        }

        @Test
        @DisplayName("D-12: Las citas pasadas y cumplidas se preservan y no se eliminan del historial")
        void citaRealizadaPermaneceEnElHistorial() {
            // Preparar
            DatosCrearCita datos = new DatosCrearCita("PAC-71", TipoCita.CONSULTA, "DOC-9", "CONS-3", fechaFuturaBase);
            ResultadoCita creada = service.programarCita(ADMIN_VALIDO, datos);
            marcarRealizada(creada.getIdCita());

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

        @Test
        @DisplayName("Conflicto si el doctor ya está ocupado a la misma hora al programar")
        void doctorOcupadoLanzaExcepcion() {
            // Preparar
            service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.CONSULTA, "DOC-1", "CONS-1", fechaFuturaBase));

            // Ejecutar y Comprobar
            DatosCrearCita citaMismoDoctor = new DatosCrearCita("PAC-2", TipoCita.CONSULTA, "DOC-1", "CONS-2", fechaFuturaBase);
            assertThrows(IllegalStateException.class, () ->
                    service.programarCita(ADMIN_VALIDO, citaMismoDoctor)
            );
        }

        @Test
        @DisplayName("Conflicto si el paciente o la sala ya tienen otra cita en la nueva fecha al reprogramar")
        void conflictosAlReprogramar() {
            // Preparar
            LocalDateTime fecha1 = fechaFuturaBase;
            LocalDateTime fecha2 = fechaFuturaBase.plusDays(1);

            // Cita 1 de PAC-1 y Cita 2 de PAC-2 (misma sala en fecha2)
            ResultadoCita c1 = service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fecha1));
            ResultadoCita c2 = service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fecha2));

            // Intentar reprogramar c1 a fecha2 -> conflicto de sala
            assertThrows(IllegalStateException.class, () ->
                    service.reprogramarCita(ADMIN_VALIDO, c1.getIdCita(), fecha2)
            );

            // Otra cita de PAC-1 en fecha2 en otra sala
            ResultadoCita c3 = service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-2", fecha2));
            // Intentar reprogramar c1 a fecha2 -> conflicto de paciente
            assertThrows(IllegalStateException.class, () ->
                    service.reprogramarCita(ADMIN_VALIDO, c1.getIdCita(), fecha2)
            );
        }
    }

    @Nested
    @DisplayName("Validación exhaustiva de parámetros y ramas de entrada (CE, VL, ERR)")
    class ValidacionesEntradaTest {

        @Test
        @DisplayName("Constructor con reloj por defecto funciona correctamente")
        void constructorPorDefecto() {
            GestionCitasAdminServiceImpl srv = new GestionCitasAdminServiceImpl(citaRepository, controlAcceso);
            assertNotNull(srv);
        }

        @Test
        @DisplayName("Constructor rechaza argumentos nulos")
        void constructorNulos() {
            assertThrows(NullPointerException.class, () -> new GestionCitasAdminServiceImpl(null, controlAcceso, fixedClock));
            assertThrows(NullPointerException.class, () -> new GestionCitasAdminServiceImpl(citaRepository, null, fixedClock));
            assertThrows(NullPointerException.class, () -> new GestionCitasAdminServiceImpl(citaRepository, controlAcceso, null));
        }

        @Test
        @DisplayName("Validaciones de usuario administrativo (nulo, vacío, espacios o no autorizado)")
        void validacionesUsuarioAdmin() {
            assertThrows(SecurityException.class, () -> service.programarCita(null, null));
            assertThrows(SecurityException.class, () -> service.programarCita("", null));
            assertThrows(SecurityException.class, () -> service.programarCita("   ", null));

            assertThrows(SecurityException.class, () -> service.cancelarCita(USUARIO_NO_ADMIN, "C-1"));
            assertThrows(SecurityException.class, () -> service.consultarCita(USUARIO_NO_ADMIN, "C-1"));
            assertThrows(SecurityException.class, () -> service.consultarHistorialPaciente(USUARIO_NO_ADMIN, "PAC-1"));
        }

        @Test
        @DisplayName("Validaciones de datos de creación de cita (nulos, vacíos y fechas pasadas)")
        void validacionesCreacionCita() {
            assertThrows(IllegalArgumentException.class, () -> service.programarCita(ADMIN_VALIDO, null));

            // Paciente inválido
            assertThrows(IllegalArgumentException.class, () ->
                    service.programarCita(ADMIN_VALIDO, new DatosCrearCita(null, TipoCita.CONSULTA, "D-1", "S-1", fechaFuturaBase)));
            assertThrows(IllegalArgumentException.class, () ->
                    service.programarCita(ADMIN_VALIDO, new DatosCrearCita("   ", TipoCita.CONSULTA, "D-1", "S-1", fechaFuturaBase)));

            // Tipo cita nulo
            assertThrows(IllegalArgumentException.class, () ->
                    service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", null, "D-1", "S-1", fechaFuturaBase)));

            // FechaHora nula o pasada
            assertThrows(IllegalArgumentException.class, () ->
                    service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.CONSULTA, "D-1", "S-1", null)));
            assertThrows(IllegalArgumentException.class, () ->
                    service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.CONSULTA, "D-1", "S-1", LocalDateTime.now(fixedClock).minusMinutes(1))));

            // Consulta con doctor vacío o espacios
            assertThrows(IllegalArgumentException.class, () ->
                    service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.CONSULTA, "   ", "S-1", fechaFuturaBase)));

            // Prueba con sala vacía o espacios
            assertThrows(IllegalArgumentException.class, () ->
                    service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, null, fechaFuturaBase)));
            assertThrows(IllegalArgumentException.class, () ->
                    service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "   ", fechaFuturaBase)));
        }

        @Test
        @DisplayName("Validaciones en reprogramación de cita")
        void validacionesReprogramacion() {
            assertThrows(IllegalArgumentException.class, () -> service.reprogramarCita(ADMIN_VALIDO, null, fechaFuturaBase));
            assertThrows(IllegalArgumentException.class, () -> service.reprogramarCita(ADMIN_VALIDO, "   ", fechaFuturaBase));
            assertThrows(IllegalArgumentException.class, () -> service.reprogramarCita(ADMIN_VALIDO, "C-1", null));
            assertThrows(IllegalArgumentException.class, () -> service.reprogramarCita(ADMIN_VALIDO, "C-1", LocalDateTime.now(fixedClock).minusSeconds(1)));
            assertThrows(IllegalArgumentException.class, () -> service.reprogramarCita(ADMIN_VALIDO, "ID-INEXISTENTE", fechaFuturaBase));
        }

        @Test
        @DisplayName("Validaciones en cancelación y consulta de cita")
        void validacionesCancelacionYConsulta() {
            // Cancelar
            assertThrows(IllegalArgumentException.class, () -> service.cancelarCita(ADMIN_VALIDO, null));
            assertThrows(IllegalArgumentException.class, () -> service.cancelarCita(ADMIN_VALIDO, "  "));
            assertThrows(IllegalArgumentException.class, () -> service.cancelarCita(ADMIN_VALIDO, "ID-INEXISTENTE"));

            // Cancelar cita existente
            ResultadoCita creada = service.programarCita(ADMIN_VALIDO, new DatosCrearCita("PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fechaFuturaBase));
            ResultadoCita cancelada = service.cancelarCita(ADMIN_VALIDO, creada.getIdCita());
            assertEquals(EstadoCita.CANCELADA, cancelada.getEstado());

            // Consultar cita
            assertThrows(IllegalArgumentException.class, () -> service.consultarCita(ADMIN_VALIDO, null));
            assertThrows(IllegalArgumentException.class, () -> service.consultarCita(ADMIN_VALIDO, "  "));
            assertThrows(IllegalArgumentException.class, () -> service.consultarCita(ADMIN_VALIDO, "ID-INEXISTENTE"));

            // Consultar historial paciente
            assertThrows(IllegalArgumentException.class, () -> service.consultarHistorialPaciente(ADMIN_VALIDO, null));
            assertThrows(IllegalArgumentException.class, () -> service.consultarHistorialPaciente(ADMIN_VALIDO, "   "));
        }
    }
}

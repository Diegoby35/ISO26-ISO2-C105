package es.uclm.esi.iso2.servidor.administracion.huecos;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.listaespera.EntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.EstadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU30 - Gestión de huecos en la agenda (Servidor)")
class GestionHuecosAgendaServiceTest {

    private static final String ADMIN = "ADMVO-1";
    private static final Instant INSTANTE = Instant.parse("2026-12-10T10:00:00Z");
    private static final Clock RELOJ = Clock.fixed(INSTANTE, ZoneOffset.UTC);
    private static final LocalDate MANANA = LocalDate.of(2026, 12, 11);

    private IAgendaRepository repoAgendas;
    private ICitaRepository repoCitas;
    private IListaEsperaRepository repoLista;
    private ISolicitudRepository repoSolicitudes;
    private ICatalogoPruebas catalogo;
    private GestionHuecosAgendaServiceImpl servicio;

    @BeforeEach
    void setUp() {
        repoAgendas = new AgendaRepositoryEnMemoria();
        repoCitas = new CitaRepositoryEnMemoria();
        repoLista = new ListaEsperaRepositoryEnMemoria();
        repoSolicitudes = new SolicitudRepositoryEnMemoria();
        catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
        servicio = new GestionHuecosAgendaServiceImpl(
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)),
                repoAgendas, repoCitas, repoLista, repoSolicitudes, catalogo, RELOJ);

        repoSolicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-RX", "PAC-1", "MED-1", "RX-TORAX",
                "Tos", "Descartar neumonía", Prioridad.PREFERENTE, LocalDateTime.now(RELOJ).minusDays(2), EstadoSolicitud.PENDIENTE));
        repoSolicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-RM", "PAC-2", "MED-2", "RM-RODILLA",
                "Dolor", "Menisco", Prioridad.URGENTE, LocalDateTime.now(RELOJ).minusDays(1), EstadoSolicitud.PENDIENTE));

        repoLista.guardar(new EntradaListaEspera("LE-RX", "PAC-1", "SOL-RX", "RX-TORAX",
                Prioridad.PREFERENTE, "Obs RX", LocalDateTime.now(RELOJ).minusHours(3), EstadoEntradaListaEspera.ACTIVA));
        repoLista.guardar(new EntradaListaEspera("LE-RM", "PAC-2", "SOL-RM", "RM-RODILLA",
                Prioridad.URGENTE, "Obs RM", LocalDateTime.now(RELOJ).minusHours(1), EstadoEntradaListaEspera.ACTIVA));
    }

    @Nested
    @DisplayName("CA3 - Control de acceso administrativo")
    class ControlAcceso {

        @Test
        @DisplayName("ERR: rechaza usuarios nulos, en blanco o no administrativos")
        void rechazaNoAdministrativos() {
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarHuecosDisponibles(null, null)),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarHuecosDisponibles("  ", null)),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarHuecosDisponibles("MED-1", null)),
                    () -> assertThrows(SecurityException.class, () -> servicio.asignarHueco("PAC-1",
                            new DatosAsignarHueco("AG-1", LocalTime.of(9, 0), "LE-RX"))));
        }
    }

    @Nested
    @DisplayName("CA1 - Detección y filtrado de huecos libres")
    class DeteccionHuecos {

        @Test
        @DisplayName("Detecta huecos libres futuros, destaca los liberados por cancelación y excluye bloqueados, ocupados o pasados")
        void detectaYDestacaCancelados() {
            // Preparar
            AgendaRealizacion agRx = new AgendaRealizacion("AG-RX", "SALA-RX", Modalidad.RADIOGRAFIA, "MED-1",
                    MANANA, LocalTime.of(9, 0), LocalTime.of(10, 30), 30);
            agRx.bloquear(LocalTime.of(10, 0), "Mantenimiento");
            repoAgendas.guardar(agRx);

            AgendaRealizacion agPasada = new AgendaRealizacion("AG-PAS", "SALA-RX", Modalidad.RADIOGRAFIA, "MED-1",
                    LocalDate.of(2026, 12, 10), LocalTime.of(9, 0), LocalTime.of(10, 0), 30);
            repoAgendas.guardar(agPasada);

            AgendaRealizacion agRealizada = new AgendaRealizacion("AG-REAL", "SALA-RM", Modalidad.RESONANCIA, "MED-2",
                    MANANA, LocalTime.of(11, 0), LocalTime.of(11, 30), 30);
            agRealizada.marcarRealizada();
            repoAgendas.guardar(agRealizada);

            repoCitas.guardar(new Cita("C-CANC", "PAC-3", TipoCita.PRUEBA_DIAGNOSTICA, null,
                    "SALA-RX", LocalDateTime.of(MANANA, LocalTime.of(9, 0)), EstadoCita.CANCELADA));
            repoCitas.guardar(new Cita("C-OCUP", "PAC-3", TipoCita.PRUEBA_DIAGNOSTICA, null,
                    "SALA-RX", LocalDateTime.of(MANANA, LocalTime.of(9, 30)), EstadoCita.PROGRAMADA));

            // Ejecutar
            ResultadoHuecosAgenda res = servicio.consultarHuecosDisponibles(ADMIN, Modalidad.RADIOGRAFIA);

            // Comprobar: solo 09:00 de AG-RX (liberado por cancelación) y solo LE-RX
            assertAll(
                    () -> assertEquals(1, res.huecos().size()),
                    () -> assertEquals(LocalTime.of(9, 0), res.huecos().get(0).hora()),
                    () -> assertTrue(res.huecos().get(0).liberadoPorCancelacion()),
                    () -> assertEquals(1, res.entradasCompatibles().size()),
                    () -> assertEquals("LE-RX", res.entradasCompatibles().get(0).idEntrada()));
        }
    }

    @Nested
    @DisplayName("CA2 - Asignación manual de lista de espera a hueco libre")
    class AsignacionManual {

        @Test
        @DisplayName("Asigna hueco válido: crea cita, marca solicitud CITADA y retira entrada de lista de espera")
        void asignaHuecoCorrectamente() {
            // Preparar
            AgendaRealizacion agRx = new AgendaRealizacion("AG-RX", "SALA-RX", Modalidad.RADIOGRAFIA, "MED-1",
                    MANANA, LocalTime.of(9, 0), LocalTime.of(9, 30), 30);
            repoAgendas.guardar(agRx);

            // Ejecutar
            ResultadoAsignacionHueco res = servicio.asignarHueco(ADMIN,
                    new DatosAsignarHueco("AG-RX", LocalTime.of(9, 0), "LE-RX"));
            ResultadoHuecosAgenda trasAsignar = servicio.consultarHuecosDisponibles(ADMIN, Modalidad.RADIOGRAFIA);

            // Comprobar
            assertAll(
                    () -> assertNotNull(res.idCita()),
                    () -> assertEquals("PAC-1", res.idPaciente()),
                    () -> assertEquals("SALA-RX", res.idSalaOEquipo()),
                    () -> assertTrue(repoCitas.buscarPorId(res.idCita()).isPresent()),
                    () -> assertEquals(EstadoSolicitud.CITADA, repoSolicitudes.buscarPorId("SOL-RX").orElseThrow().estado()),
                    () -> assertEquals(EstadoEntradaListaEspera.RETIRADA, repoLista.buscarPorId("LE-RX").orElseThrow().estado()),
                    () -> assertTrue(trasAsignar.huecos().isEmpty()),
                    () -> assertTrue(trasAsignar.entradasCompatibles().isEmpty()));
        }

        @Test
        @DisplayName("ERR/CE: rechaza datos inválidos, modalidad incompatible, hueco bloqueado/ocupado y conflictos")
        void rechazaAsignacionesInvalidas() {
            // Preparar
            AgendaRealizacion agRx = new AgendaRealizacion("AG-RX", "SALA-RX", Modalidad.RADIOGRAFIA, "MED-1",
                    MANANA, LocalTime.of(9, 0), LocalTime.of(10, 30), 30);
            agRx.bloquear(LocalTime.of(9, 30), "Bloqueado");
            repoAgendas.guardar(agRx);

            repoCitas.guardar(new Cita("C-OCUP", "PAC-3", TipoCita.PRUEBA_DIAGNOSTICA, null,
                    "SALA-RX", LocalDateTime.of(MANANA, LocalTime.of(10, 0)), EstadoCita.PROGRAMADA));
            repoCitas.guardar(new Cita("C-PAC1", "PAC-1", TipoCita.CONSULTA, "MED-1",
                    null, LocalDateTime.of(MANANA, LocalTime.of(9, 0)), EstadoCita.PROGRAMADA));

            // Ejecutar & Comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.asignarHueco(ADMIN, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.asignarHueco(ADMIN,
                            new DatosAsignarHueco(" ", LocalTime.of(9, 0), "LE-RX"))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.asignarHueco(ADMIN,
                            new DatosAsignarHueco("AG-RX", null, "LE-RX"))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.asignarHueco(ADMIN,
                            new DatosAsignarHueco("AG-RX", LocalTime.of(9, 0), " "))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.asignarHueco(ADMIN,
                            new DatosAsignarHueco("AG-NO", LocalTime.of(9, 0), "LE-RX"))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.asignarHueco(ADMIN,
                            new DatosAsignarHueco("AG-RX", LocalTime.of(12, 0), "LE-RX"))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.asignarHueco(ADMIN,
                            new DatosAsignarHueco("AG-RX", LocalTime.of(9, 0), "LE-NO"))),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.asignarHueco(ADMIN,
                            new DatosAsignarHueco("AG-RX", LocalTime.of(9, 30), "LE-RX"))),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.asignarHueco(ADMIN,
                            new DatosAsignarHueco("AG-RX", LocalTime.of(10, 0), "LE-RX"))),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.asignarHueco(ADMIN,
                            new DatosAsignarHueco("AG-RX", LocalTime.of(9, 0), "LE-RM"))),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.asignarHueco(ADMIN,
                            new DatosAsignarHueco("AG-RX", LocalTime.of(9, 0), "LE-RX"))));
        }

        @Test
        @DisplayName("Concurrencia: dos asignaciones simultáneas al mismo hueco solo permiten una")
        void concurrenciaMismoHueco() throws Exception {
            // Preparar
            AgendaRealizacion agRx = new AgendaRealizacion("AG-RX", "SALA-RX", Modalidad.RADIOGRAFIA, "MED-1",
                    MANANA, LocalTime.of(9, 0), LocalTime.of(9, 30), 30);
            repoAgendas.guardar(agRx);
            repoSolicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-RX-2", "PAC-2", "MED-1", "RX-TORAX",
                    "Tos", "Control", Prioridad.ORDINARIA, LocalDateTime.now(RELOJ).minusDays(1), EstadoSolicitud.PENDIENTE));
            repoLista.guardar(new EntradaListaEspera("LE-RX-2", "PAC-2", "SOL-RX-2", "RX-TORAX",
                    Prioridad.ORDINARIA, "", LocalDateTime.now(RELOJ), EstadoEntradaListaEspera.ACTIVA));

            ExecutorService pool = Executors.newFixedThreadPool(2);
            try {
                Callable<Boolean> t1 = () -> intentarAsignar("LE-RX");
                Callable<Boolean> t2 = () -> intentarAsignar("LE-RX-2");
                List<Future<Boolean>> resultados = pool.invokeAll(List.of(t1, t2));
                long exitos = resultados.stream().filter(f -> {
                    try {
                        return f.get();
                    } catch (Exception e) {
                        return false;
                    }
                }).count();
                assertEquals(1, exitos);
            } finally {
                pool.shutdownNow();
            }
        }

        private boolean intentarAsignar(String idEntrada) {
            try {
                servicio.asignarHueco(ADMIN, new DatosAsignarHueco("AG-RX", LocalTime.of(9, 0), idEntrada));
                return true;
            } catch (IllegalStateException e) {
                return false;
            }
        }
    }
}

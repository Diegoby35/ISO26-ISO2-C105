package es.uclm.esi.iso2.servidor.administracion.listaespera;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.listaespera.EstadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.paciente.PacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU28 - Gestión de la lista de espera (Servidor)")
class GestionListaEsperaServiceTest {

    private static final String ADMIN = "ADMVO-1";
    private static final String NO_ADMIN = "MED-1";
    private static final Instant INSTANTE = Instant.parse("2026-11-29T12:00:00Z");

    private Clock relojFijo;
    private IListaEsperaRepository repoLista;
    private ISolicitudRepository repoSolicitudes;
    private IPacienteRepository repoPacientes;
    private GestionListaEsperaServiceImpl servicio;

    @BeforeEach
    void setUp() {
        relojFijo = Clock.fixed(INSTANTE, ZoneOffset.UTC);
        repoLista = new ListaEsperaRepositoryEnMemoria();
        repoSolicitudes = new SolicitudRepositoryEnMemoria();
        repoPacientes = new PacienteRepositoryEnMemoria(Map.of());

        repoPacientes.darDeAlta(new FichaPaciente("PAC-1", new DocumentoIdentidad("00000000T"),
                "Ana", "Pérez", LocalDate.of(1980, 1, 1), "", ""));
        repoPacientes.darDeAlta(new FichaPaciente("PAC-2", new DocumentoIdentidad("00000001R"),
                "Luis", "Gómez", LocalDate.of(1975, 5, 12), "", ""));

        LocalDateTime ahora = LocalDateTime.now(relojFijo);
        repoSolicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-1", "PAC-1", "MED-1", "RX-TORAX",
                "Tos", "Descartar neumonía", Prioridad.PREFERENTE, ahora.minusHours(3), EstadoSolicitud.PENDIENTE));
        repoSolicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-2", "PAC-2", "MED-1", "TAC-CRANEO",
                "Cefalea", "Descartar lesión", Prioridad.URGENTE, ahora.minusHours(2), EstadoSolicitud.PENDIENTE));
        repoSolicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-3", "PAC-1", "MED-1", "ECO-ABD",
                "Dolor", "Control", Prioridad.ORDINARIA, ahora.minusHours(1), EstadoSolicitud.PENDIENTE));

        servicio = new GestionListaEsperaServiceImpl(
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)),
                repoLista,
                repoSolicitudes,
                repoPacientes,
                relojFijo);
    }

    @Nested
    @DisplayName("CA5 - Control de acceso")
    class ControlAcceso {

        @Test
        @DisplayName("Rechaza usuarios nulos, vacíos o no administrativos antes de tocar datos")
        void rechazaNoAdministrativos() {
            // Preparar
            DatosAltaListaEspera alta = new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.URGENTE, "");

            // Ejecutar y Comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarListaEspera(NO_ADMIN, null)),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarListaEspera(null, null)),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarListaEspera("  ", null)),
                    () -> assertThrows(SecurityException.class, () -> servicio.anadirEntrada(NO_ADMIN, alta)),
                    () -> assertThrows(SecurityException.class, () -> servicio.retirarEntrada(NO_ADMIN, "LE-1")));
            assertTrue(repoLista.obtenerTodas().isEmpty());
        }
    }

    @Nested
    @DisplayName("CA1 - Alta y marca temporal")
    class AltaYMarcaTemporal {

        @Test
        @DisplayName("Añade solicitud válida con marca temporal del Clock y estado ACTIVA")
        void anadeSolicitudValida() {
            // Preparar
            DatosAltaListaEspera datos = new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.PREFERENTE, " Avisar 24h antes ");

            // Ejecutar
            ResultadoEntradaListaEspera res = servicio.anadirEntrada(ADMIN, datos);

            // Comprobar
            assertAll(
                    () -> assertTrue(res.idEntrada().startsWith("LE-")),
                    () -> assertEquals("PAC-1", res.idPaciente()),
                    () -> assertEquals("SOL-1", res.idSolicitud()),
                    () -> assertEquals("RX-TORAX", res.codigoTipoPrueba()),
                    () -> assertEquals(Prioridad.PREFERENTE, res.prioridad()),
                    () -> assertEquals("Avisar 24h antes", res.observaciones()),
                    () -> assertEquals(LocalDateTime.now(relojFijo), res.fechaInclusion()),
                    () -> assertEquals(EstadoEntradaListaEspera.ACTIVA, res.estado()),
                    () -> assertTrue(res.retirable()));
        }

        @Test
        @DisplayName("Constructor por defecto sin Clock funciona correctamente y valida nulos")
        void constructorSinClock() {
            // Preparar & Ejecutar
            var acceso = new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN));
            GestionListaEsperaServiceImpl srv = new GestionListaEsperaServiceImpl(
                    acceso, repoLista, repoSolicitudes, repoPacientes);

            // Comprobar
            assertAll(
                    () -> assertNotNull(srv.consultarListaEspera(ADMIN, null)),
                    () -> assertThrows(NullPointerException.class, () -> new GestionListaEsperaServiceImpl(null, repoLista, repoSolicitudes, repoPacientes, relojFijo)),
                    () -> assertThrows(NullPointerException.class, () -> new GestionListaEsperaServiceImpl(acceso, null, repoSolicitudes, repoPacientes, relojFijo)),
                    () -> assertThrows(NullPointerException.class, () -> new GestionListaEsperaServiceImpl(acceso, repoLista, null, repoPacientes, relojFijo)),
                    () -> assertThrows(NullPointerException.class, () -> new GestionListaEsperaServiceImpl(acceso, repoLista, repoSolicitudes, null, relojFijo)),
                    () -> assertThrows(NullPointerException.class, () -> new GestionListaEsperaServiceImpl(acceso, repoLista, repoSolicitudes, repoPacientes, null)));
        }
    }

    @Nested
    @DisplayName("CA2 - Validaciones de integridad, estado y duplicados")
    class ValidacionesAlta {

        @Test
        @DisplayName("ERR y VL: rechaza campos obligatorios nulos, en blanco o observaciones > 500 chars y acepta 500 exactos")
        void rechazaCamposObligatorios() {
            String obsLimite = "a".repeat(500);
            String obsLarga = "a".repeat(501);
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.anadirEntrada(ADMIN, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera(null, "SOL-1", Prioridad.ORDINARIA, ""))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera("  ", "SOL-1", Prioridad.ORDINARIA, ""))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera("PAC-1", null, Prioridad.ORDINARIA, ""))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera("PAC-1", "", Prioridad.ORDINARIA, ""))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera("PAC-1", "SOL-1", null, ""))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.ORDINARIA, obsLarga))),
                    () -> assertEquals(obsLimite, servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.ORDINARIA, obsLimite)).observaciones()));
        }

        @Test
        @DisplayName("ERR: rechaza si el paciente o la solicitud no existen o no coinciden")
        void rechazaInexistentesOCruzados() {
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera("PAC-NO", "SOL-1", Prioridad.ORDINARIA, ""))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera("PAC-1", "SOL-NO", Prioridad.ORDINARIA, ""))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera("PAC-1", "SOL-2", Prioridad.ORDINARIA, ""))));
        }

        @ParameterizedTest(name = "Rechaza solicitud en estado {0}")
        @EnumSource(value = EstadoSolicitud.class, names = {"CITADA", "REALIZADA", "INFORMADA", "CANCELADA"})
        @DisplayName("CE: rechaza solicitudes en estados no elegibles")
        void rechazaEstadosNoElegibles(EstadoSolicitud estadoNoElegible) {
            // Preparar
            repoSolicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EST", "PAC-1", "MED-1", "RX-TORAX",
                    "Ind", "Just", Prioridad.ORDINARIA, LocalDateTime.now(relojFijo), estadoNoElegible));

            // Ejecutar & Comprobar
            assertThrows(IllegalStateException.class, () -> servicio.anadirEntrada(ADMIN,
                    new DatosAltaListaEspera("PAC-1", "SOL-EST", Prioridad.ORDINARIA, "")));
        }

        @Test
        @DisplayName("ERR: rechaza duplicar entrada activa para la misma solicitud")
        void rechazaDuplicadoActivo() {
            // Preparar
            servicio.anadirEntrada(ADMIN, new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.PREFERENTE, ""));

            // Ejecutar & Comprobar
            assertThrows(IllegalStateException.class, () -> servicio.anadirEntrada(ADMIN,
                    new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.URGENTE, "Duplicada")));
        }
    }

    @Nested
    @DisplayName("CA3 - Consulta, ordenación y filtros")
    class ConsultaYOrdenacion {

        @Test
        @DisplayName("Ordena por prioridad (URGENTE > PREFERENTE > ORDINARIA) y por llegada a igual prioridad")
        void ordenaPorPrioridadYLlegada() {
            // Preparar: SOL-3 (ORDINARIA a t0), SOL-1 (PREFERENTE a t0+1m), SOL-2 (URGENTE a t0+2m)
            // y otro URGENTE antes (en t0-1h)
            repoSolicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-4", "PAC-2", "MED-1", "MAMO",
                    "Ind", "Just", Prioridad.URGENTE, LocalDateTime.now(relojFijo), EstadoSolicitud.PENDIENTE));

            GestionListaEsperaServiceImpl srvT0 = new GestionListaEsperaServiceImpl(
                    new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)), repoLista, repoSolicitudes, repoPacientes,
                    Clock.fixed(INSTANTE, ZoneOffset.UTC));
            srvT0.anadirEntrada(ADMIN, new DatosAltaListaEspera("PAC-1", "SOL-3", Prioridad.ORDINARIA, ""));

            GestionListaEsperaServiceImpl srvT1 = new GestionListaEsperaServiceImpl(
                    new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)), repoLista, repoSolicitudes, repoPacientes,
                    Clock.fixed(INSTANTE.plusSeconds(60), ZoneOffset.UTC));
            srvT1.anadirEntrada(ADMIN, new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.PREFERENTE, ""));

            GestionListaEsperaServiceImpl srvT2 = new GestionListaEsperaServiceImpl(
                    new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)), repoLista, repoSolicitudes, repoPacientes,
                    Clock.fixed(INSTANTE.plusSeconds(120), ZoneOffset.UTC));
            srvT2.anadirEntrada(ADMIN, new DatosAltaListaEspera("PAC-2", "SOL-2", Prioridad.URGENTE, ""));

            GestionListaEsperaServiceImpl srvAntes = new GestionListaEsperaServiceImpl(
                    new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)), repoLista, repoSolicitudes, repoPacientes,
                    Clock.fixed(INSTANTE.minusSeconds(3600), ZoneOffset.UTC));
            srvAntes.anadirEntrada(ADMIN, new DatosAltaListaEspera("PAC-2", "SOL-4", Prioridad.URGENTE, ""));

            // Ejecutar
            List<ResultadoEntradaListaEspera> lista = servicio.consultarListaEspera(ADMIN, null).entradas();

            // Comprobar: SOL-4 (URGENTE t-1h), SOL-2 (URGENTE t+2m), SOL-1 (PREFERENTE), SOL-3 (ORDINARIA)
            assertEquals(List.of("SOL-4", "SOL-2", "SOL-1", "SOL-3"),
                    lista.stream().map(ResultadoEntradaListaEspera::idSolicitud).toList());
        }

        @Test
        @DisplayName("Filtra correctamente por paciente, tipo de prueba y prioridad")
        void filtraPorCriterios() {
            // Preparar
            servicio.anadirEntrada(ADMIN, new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.PREFERENTE, ""));
            servicio.anadirEntrada(ADMIN, new DatosAltaListaEspera("PAC-2", "SOL-2", Prioridad.URGENTE, ""));
            servicio.anadirEntrada(ADMIN, new DatosAltaListaEspera("PAC-1", "SOL-3", Prioridad.ORDINARIA, ""));

            // Ejecutar y Comprobar
            assertAll(
                    () -> assertEquals(2, servicio.consultarListaEspera(ADMIN,
                            new DatosFiltroListaEspera("pac-1", null, null)).entradas().size()),
                    () -> assertEquals(1, servicio.consultarListaEspera(ADMIN,
                            new DatosFiltroListaEspera(null, "tac-craneo", null)).entradas().size()),
                    () -> assertEquals(1, servicio.consultarListaEspera(ADMIN,
                            new DatosFiltroListaEspera(null, null, Prioridad.ORDINARIA)).entradas().size()),
                    () -> assertEquals(3, servicio.consultarListaEspera(ADMIN,
                            new DatosFiltroListaEspera("  ", " ", null)).entradas().size()),
                    () -> assertTrue(servicio.consultarListaEspera(ADMIN,
                            new DatosFiltroListaEspera("PAC-1", "TAC-CRANEO", null)).entradas().isEmpty()),
                    () -> assertTrue(servicio.consultarListaEspera(ADMIN,
                            new DatosFiltroListaEspera(null, null, Prioridad.URGENTE)).entradas().stream()
                            .allMatch(e -> e.prioridad() == Prioridad.URGENTE)),
                    () -> assertTrue(servicio.consultarListaEspera(ADMIN,
                            new DatosFiltroListaEspera("PAC-1", "RX-TORAX", Prioridad.ORDINARIA)).entradas().isEmpty()));
        }
    }

    @Nested
    @DisplayName("CA4 - Retirada controlada")
    class Retirada {

        @Test
        @DisplayName("Retira una entrada activa dejándola fuera de la lista activa pero preservada")
        void retiraEntradaActiva() {
            // Preparar
            ResultadoEntradaListaEspera creada = servicio.anadirEntrada(ADMIN,
                    new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.PREFERENTE, ""));

            // Ejecutar
            ResultadoEntradaListaEspera retirada = servicio.retirarEntrada(ADMIN, creada.idEntrada());

            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoEntradaListaEspera.RETIRADA, retirada.estado()),
                    () -> assertFalse(retirada.retirable()),
                    () -> assertTrue(servicio.consultarListaEspera(ADMIN, null).entradas().isEmpty()),
                    () -> assertEquals(1, repoLista.obtenerTodas().size()),
                    () -> assertDoesNotThrow(() -> servicio.anadirEntrada(ADMIN,
                            new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.URGENTE, "Re-incluida"))));
        }

        @Test
        @DisplayName("ERR: rechaza retirar entrada inexistente, nula o ya retirada")
        void rechazaRetiradaInvalida() {
            // Preparar
            ResultadoEntradaListaEspera creada = servicio.anadirEntrada(ADMIN,
                    new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.PREFERENTE, ""));
            servicio.retirarEntrada(ADMIN, creada.idEntrada());

            // Ejecutar & Comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.retirarEntrada(ADMIN, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.retirarEntrada(ADMIN, "  ")),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.retirarEntrada(ADMIN, "LE-NO-EXISTE")),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.retirarEntrada(ADMIN, creada.idEntrada())));
        }
    }

    @Nested
    @DisplayName("CU29 - Modificación de prioridad en lista de espera")
    class ModificacionPrioridad {

        @Test
        @DisplayName("CA1/CA2: cambia prioridad conservando fechaInclusion, reordena la cola y no altera la solicitud")
        void modificaPrioridadYReordenaConservandoFecha() {
            // Preparar: SOL-3 (ORDINARIA a t0), SOL-1 (PREFERENTE a t0+1m), SOL-2 (URGENTE a t0+2m)
            GestionListaEsperaServiceImpl srvT0 = new GestionListaEsperaServiceImpl(
                    new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)), repoLista, repoSolicitudes, repoPacientes,
                    Clock.fixed(INSTANTE, ZoneOffset.UTC));
            ResultadoEntradaListaEspera eOrd = srvT0.anadirEntrada(
                    ADMIN, new DatosAltaListaEspera("PAC-1", "SOL-3", Prioridad.ORDINARIA, "Inicial"));

            GestionListaEsperaServiceImpl srvT1 = new GestionListaEsperaServiceImpl(
                    new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)), repoLista, repoSolicitudes, repoPacientes,
                    Clock.fixed(INSTANTE.plusSeconds(60), ZoneOffset.UTC));
            srvT1.anadirEntrada(ADMIN, new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.PREFERENTE, ""));

            GestionListaEsperaServiceImpl srvT2 = new GestionListaEsperaServiceImpl(
                    new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)), repoLista, repoSolicitudes, repoPacientes,
                    Clock.fixed(INSTANTE.plusSeconds(120), ZoneOffset.UTC));
            srvT2.anadirEntrada(ADMIN, new DatosAltaListaEspera("PAC-2", "SOL-2", Prioridad.URGENTE, ""));

            // Ejecutar: subir eOrd (t0) a URGENTE con motivo
            ResultadoEntradaListaEspera actualizada = servicio.modificarPrioridad(
                    ADMIN, eOrd.idEntrada(), Prioridad.URGENTE, "Empeoramiento clínico");
            List<ResultadoEntradaListaEspera> cola = servicio.consultarListaEspera(ADMIN, null).entradas();

            // Comprobar: eOrd (SOL-3) conserva fecha t0 y pasa delante de SOL-2 (t0+2m)
            assertAll(
                    () -> assertEquals(Prioridad.URGENTE, actualizada.prioridad()),
                    () -> assertEquals("Empeoramiento clínico", actualizada.observaciones()),
                    () -> assertEquals(eOrd.fechaInclusion(), actualizada.fechaInclusion()),
                    () -> assertEquals(List.of("SOL-3", "SOL-2", "SOL-1"),
                            cola.stream().map(ResultadoEntradaListaEspera::idSolicitud).toList()),
                    () -> assertEquals(Prioridad.ORDINARIA, repoSolicitudes.buscarPorId("SOL-3").orElseThrow().prioridad()));
        }

        @Test
        @DisplayName("CE: conserva observaciones previas si el motivo es nulo o blanco y admite 500 caracteres")
        void conservaObservacionesSiMotivoBlanco() {
            // Preparar
            ResultadoEntradaListaEspera creada = servicio.anadirEntrada(ADMIN,
                    new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.PREFERENTE, "Obs previa"));
            String limite = "x".repeat(500);

            // Ejecutar
            ResultadoEntradaListaEspera sinMotivo = servicio.modificarPrioridad(ADMIN, creada.idEntrada(), Prioridad.ORDINARIA, "   ");
            ResultadoEntradaListaEspera conLimite = servicio.modificarPrioridad(ADMIN, creada.idEntrada(), Prioridad.URGENTE, limite);

            // Comprobar
            assertAll(
                    () -> assertEquals("Obs previa", sinMotivo.observaciones()),
                    () -> assertEquals(limite, conLimite.observaciones()));
        }

        @Test
        @DisplayName("CA5/CA3: rechaza acceso no autorizado, datos inválidos, entrada retirada y misma prioridad")
        void rechazaModificacionesInvalidas() {
            // Preparar
            ResultadoEntradaListaEspera activa = servicio.anadirEntrada(ADMIN,
                    new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.PREFERENTE, ""));
            ResultadoEntradaListaEspera retirada = servicio.anadirEntrada(ADMIN,
                    new DatosAltaListaEspera("PAC-2", "SOL-2", Prioridad.ORDINARIA, ""));
            servicio.retirarEntrada(ADMIN, retirada.idEntrada());

            // Ejecutar & Comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class,
                            () -> servicio.modificarPrioridad("MED-1", activa.idEntrada(), Prioridad.URGENTE, "Motivo")),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.modificarPrioridad(ADMIN, null, Prioridad.URGENTE, "Motivo")),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.modificarPrioridad(ADMIN, "  ", Prioridad.URGENTE, "Motivo")),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.modificarPrioridad(ADMIN, activa.idEntrada(), null, "Motivo")),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.modificarPrioridad(ADMIN, activa.idEntrada(), Prioridad.URGENTE, "a".repeat(501))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.modificarPrioridad(ADMIN, "LE-NO-EXISTE", Prioridad.URGENTE, "Motivo")),
                    () -> assertThrows(IllegalStateException.class,
                            () -> servicio.modificarPrioridad(ADMIN, retirada.idEntrada(), Prioridad.URGENTE, "Motivo")),
                    () -> assertThrows(IllegalStateException.class,
                            () -> servicio.modificarPrioridad(ADMIN, activa.idEntrada(), Prioridad.PREFERENTE, "Misma")));
        }
    }
}

package es.uclm.esi.iso2.servidor.administracion.agendas;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.agenda.medico.EventoAgendaMedicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.medico.IEventoAgendaMedicoRepository;
import es.uclm.esi.iso2.servidor.agenda.medico.TipoEvento;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CU27 - Gestión de agenda diaria de los médicos (Servidor)")
class GestionAgendaDiariaServiceTest {

    private IEventoAgendaMedicoRepository repositorio;
    private IControlAccesoAdministrativo controlAcceso;
    private GestionAgendaDiariaServiceImpl servicio;
    private final Clock relojFijo = Clock.fixed(Instant.parse("2026-11-24T10:00:00Z"), ZoneId.of("UTC"));
    private final LocalDate hoy = LocalDate.now(relojFijo);

    private static final String ADMIN_VALIDO = "ADMIN-1";
    private static final String NO_ADMIN = "MEDICO-1";
    private static final String DOCTOR = "DOC-101";

    @BeforeEach
    void setUp() {
        repositorio = new EventoAgendaMedicoRepositoryEnMemoria();
        controlAcceso = new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN_VALIDO));
        servicio = new GestionAgendaDiariaServiceImpl(controlAcceso, repositorio, relojFijo);
    }

    @Nested
    @DisplayName("CA3: Control de acceso para administrativo")
    class ControlAcceso {

        @Test
        @DisplayName("Rechazar operaciones si el usuario no es administrativo")
        void rechazarSiNoEsAdministrativo() {
            // Preparar
            DatosCrearEvento crear = new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "Test");
            DatosModificarEvento mod = new DatosModificarEvento("EV-1", LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "Test");

            // Ejecutar y Comprobar
            assertThrows(SecurityException.class, () -> servicio.consultarAgendaDiaria(NO_ADMIN, DOCTOR, hoy));
            assertThrows(SecurityException.class, () -> servicio.crearEvento(NO_ADMIN, crear));
            assertThrows(SecurityException.class, () -> servicio.modificarEvento(NO_ADMIN, mod));
            assertThrows(SecurityException.class, () -> servicio.consultarEvento(NO_ADMIN, "EV-1"));
        }
    }

    @Nested
    @DisplayName("CA1: Crear y consultar eventos")
    class CrearYConsultar {

        @Test
        @DisplayName("Crear evento válido correctamente")
        void crearEventoValido() {
            // Preparar
            DatosCrearEvento datos = new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(8, 30), LocalTime.of(10, 0), TipoEvento.CONSULTA, "Consulta primaria");

            // Ejecutar
            ResultadoEventoAgenda res = servicio.crearEvento(ADMIN_VALIDO, datos);

            // Comprobar
            assertNotNull(res);
            assertNotNull(res.id());
            assertEquals(DOCTOR, res.idDoctor());
            assertEquals(hoy, res.fecha());
            assertEquals(LocalTime.of(8, 30), res.horaInicio());
            assertEquals(LocalTime.of(10, 0), res.horaFin());
            assertEquals(TipoEvento.CONSULTA, res.tipo());
            assertEquals("Consulta primaria", res.descripcion());

            // Comprobar consulta diaria
            List<ResultadoEventoAgenda> agenda = servicio.consultarAgendaDiaria(ADMIN_VALIDO, DOCTOR, hoy);
            assertEquals(1, agenda.size());
            assertEquals(res.id(), agenda.get(0).id());
        }

        @Test
        @DisplayName("Rechazar creación con datos nulos o inválidos")
        void rechazarCreacionDatosInvalidos() {
            // Preparar, Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.crearEvento(ADMIN_VALIDO, null));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.crearEvento(ADMIN_VALIDO, new DatosCrearEvento("", hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "d")));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.crearEvento(ADMIN_VALIDO, new DatosCrearEvento(DOCTOR, null, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "d")));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.crearEvento(ADMIN_VALIDO, new DatosCrearEvento(DOCTOR, hoy, null, LocalTime.of(10, 0), TipoEvento.CONSULTA, "d")));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.crearEvento(ADMIN_VALIDO, new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(9, 0), null, TipoEvento.CONSULTA, "d")));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.crearEvento(ADMIN_VALIDO, new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(10, 0), LocalTime.of(9, 0), TipoEvento.CONSULTA, "d")));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.crearEvento(ADMIN_VALIDO, new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), null, "d")));
        }

        @Test
        @DisplayName("Consultar evento por ID")
        void consultarEventoPorId() {
            // Preparar
            ResultadoEventoAgenda creado = servicio.crearEvento(ADMIN_VALIDO,
                    new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "d"));

            // Ejecutar
            ResultadoEventoAgenda res = servicio.consultarEvento(ADMIN_VALIDO, creado.id());

            // Comprobar
            assertEquals(creado.id(), res.id());
            assertThrows(IllegalArgumentException.class, () -> servicio.consultarEvento(ADMIN_VALIDO, "ID-NO-EXISTE"));
            assertThrows(IllegalArgumentException.class, () -> servicio.consultarEvento(ADMIN_VALIDO, "   "));
        }

        @Test
        @DisplayName("Validación en consulta de agenda diaria")
        void validacionConsultaDiaria() {
            // Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.consultarAgendaDiaria(ADMIN_VALIDO, null, hoy));
            assertThrows(IllegalArgumentException.class, () -> servicio.consultarAgendaDiaria(ADMIN_VALIDO, "  ", hoy));
            assertThrows(IllegalArgumentException.class, () -> servicio.consultarAgendaDiaria(ADMIN_VALIDO, DOCTOR, null));
        }
    }

    @Nested
    @DisplayName("CA2: Detección y advertencia de solapamientos")
    class Solapamientos {

        @Test
        @DisplayName("Advertir al intentar crear un evento que solapa con uno existente del mismo doctor y día")
        void advertenciaSolapamientoAlCrear() {
            // Preparar: Evento existente de 10:00 a 12:00
            servicio.crearEvento(ADMIN_VALIDO, new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(10, 0), LocalTime.of(12, 0), TipoEvento.CONSULTA, "E1"));

            // Ejecutar y Comprobar: Intentar crear evento de 11:00 a 13:00 -> IllegalStateException
            DatosCrearEvento solapado = new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(11, 0), LocalTime.of(13, 0), TipoEvento.REUNION, "E2");
            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> servicio.crearEvento(ADMIN_VALIDO, solapado));
            assertTrue(ex.getMessage().contains("Conflicto"), "Debe advertir sobre el solapamiento");

            // Comprobar que en otro día u otro doctor NO hay conflicto
            assertDoesNotThrow(() ->
                    servicio.crearEvento(ADMIN_VALIDO, new DatosCrearEvento("OTRO-DOC", hoy, LocalTime.of(11, 0), LocalTime.of(13, 0), TipoEvento.REUNION, "E2")));
            assertDoesNotThrow(() ->
                    servicio.crearEvento(ADMIN_VALIDO, new DatosCrearEvento(DOCTOR, hoy.plusDays(1), LocalTime.of(11, 0), LocalTime.of(13, 0), TipoEvento.REUNION, "E2")));
        }

        @Test
        @DisplayName("Advertir al intentar modificar un evento haciendo que solape con otro existente")
        void advertenciaSolapamientoAlModificar() {
            // Preparar: Dos eventos separados
            ResultadoEventoAgenda e1 = servicio.crearEvento(ADMIN_VALIDO,
                    new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "E1"));
            ResultadoEventoAgenda e2 = servicio.crearEvento(ADMIN_VALIDO,
                    new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(11, 0), LocalTime.of(12, 0), TipoEvento.REUNION, "E2"));

            // Ejecutar y Comprobar: Mover e2 a 09:30 - 10:30 (solapa con e1)
            DatosModificarEvento modSolapado = new DatosModificarEvento(e2.id(), LocalTime.of(9, 30), LocalTime.of(10, 30), TipoEvento.DOCENCIA, "Modificado");
            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> servicio.modificarEvento(ADMIN_VALIDO, modSolapado));
            assertTrue(ex.getMessage().contains("Conflicto"));

            // Mover e2 sin solapar (por ejemplo 12:00 a 13:00) debe funcionar
            DatosModificarEvento modValido = new DatosModificarEvento(e2.id(), LocalTime.of(12, 0), LocalTime.of(13, 0), TipoEvento.DOCENCIA, "Modificado OK");
            assertDoesNotThrow(() -> servicio.modificarEvento(ADMIN_VALIDO, modValido));
        }

        @Test
        @DisplayName("Modificar evento manteniendo su misma franja no genera falso solapamiento consigo mismo")
        void modificarMismoHorarioSinFalsoSolapamiento() {
            // Preparar
            ResultadoEventoAgenda e1 = servicio.crearEvento(ADMIN_VALIDO,
                    new DatosCrearEvento(DOCTOR, hoy, LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "E1"));

            // Ejecutar: Cambiar solo descripción o tipo en la misma franja
            DatosModificarEvento mod = new DatosModificarEvento(e1.id(), LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.GUARDIA, "Cambio tipo");
            ResultadoEventoAgenda res = servicio.modificarEvento(ADMIN_VALIDO, mod);

            // Comprobar
            assertEquals(TipoEvento.GUARDIA, res.tipo());
            assertEquals("Cambio tipo", res.descripcion());
        }

        @Test
        @DisplayName("Validación de datos en modificación")
        void validacionModificacion() {
            // Preparar, Ejecutar y Comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.modificarEvento(ADMIN_VALIDO, null));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.modificarEvento(ADMIN_VALIDO, new DatosModificarEvento("  ", LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "d")));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.modificarEvento(ADMIN_VALIDO, new DatosModificarEvento("NO-EXISTE", LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "d")));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.modificarEvento(ADMIN_VALIDO, new DatosModificarEvento("EV-1", null, LocalTime.of(10, 0), TipoEvento.CONSULTA, "d")));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.modificarEvento(ADMIN_VALIDO, new DatosModificarEvento("EV-1", LocalTime.of(9, 0), null, TipoEvento.CONSULTA, "d")));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.modificarEvento(ADMIN_VALIDO, new DatosModificarEvento("EV-1", LocalTime.of(10, 0), LocalTime.of(9, 0), TipoEvento.CONSULTA, "d")));
            assertThrows(IllegalArgumentException.class, () ->
                    servicio.modificarEvento(ADMIN_VALIDO, new DatosModificarEvento("EV-1", LocalTime.of(9, 0), LocalTime.of(10, 0), null, "d")));
        }
    }

    @Nested
    @DisplayName("Fábrica de gestión de agenda diaria")
    class Fabrica {

        @Test
        @DisplayName("Fábrica crea servicio con datos de ejemplo poblados")
        void fabricaConDatosDeEjemplo() {
            // Preparar y Ejecutar
            IGestionAgendaDiariaService srv = FabricaGestionAgendaDiaria.crearConDatosDeEjemplo();

            // Comprobar que el administrativo de ejemplo puede consultar eventos precargados
            List<ResultadoEventoAgenda> eventos = srv.consultarAgendaDiaria(
                    FabricaGestionAgendaDiaria.ADMINISTRATIVO_EJEMPLO,
                    FabricaGestionAgendaDiaria.MEDICO_EJEMPLO,
                    LocalDate.now()
            );

            assertFalse(eventos.isEmpty());
            assertTrue(eventos.stream().anyMatch(e -> e.id().equals(FabricaGestionAgendaDiaria.EVENTO_EJEMPLO_ID)));
        }
    }
}

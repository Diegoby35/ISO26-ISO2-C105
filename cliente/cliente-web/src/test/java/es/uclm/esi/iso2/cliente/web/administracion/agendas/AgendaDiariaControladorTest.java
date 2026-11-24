package es.uclm.esi.iso2.cliente.web.administracion.agendas;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.agendas.RespuestaAgendaDiaria.TipoError;
import es.uclm.esi.iso2.servidor.administracion.agendas.DatosCrearEvento;
import es.uclm.esi.iso2.servidor.administracion.agendas.DatosModificarEvento;
import es.uclm.esi.iso2.servidor.administracion.agendas.IGestionAgendaDiariaService;
import es.uclm.esi.iso2.servidor.administracion.agendas.ResultadoEventoAgenda;
import es.uclm.esi.iso2.servidor.agenda.medico.TipoEvento;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CU27 cliente - AgendaDiariaControlador")
class AgendaDiariaControladorTest {

    private ServicioFalso servicioFalso;
    private AgendaDiariaControlador controlador;

    @BeforeEach
    void setUp() {
        servicioFalso = new ServicioFalso();
        controlador = new AgendaDiariaControlador(servicioFalso);
    }

    @Nested
    @DisplayName("Llamadas correctas y conversión de datos")
    class LlamadasCorrectas {

        @Test
        @DisplayName("Consultar agenda con datos válidos")
        void consultarValido() {
            // Preparar
            servicioFalso.eventosADevolver = List.of(
                    new ResultadoEventoAgenda("EV-1", "DOC-1", LocalDate.of(2026, 11, 24),
                            LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "Test")
            );

            // Ejecutar
            RespuestaAgendaDiaria resp = controlador.consultar("ADMIN-1", "DOC-1", "2026-11-24");

            // Comprobar
            assertTrue(resp.esCorrecta());
            assertEquals(1, resp.eventos().size());
            assertEquals("EV-1", resp.eventos().get(0).id());
        }

        @Test
        @DisplayName("Crear evento con formulario válido")
        void crearValido() {
            // Preparar
            FormularioEvento form = new FormularioEvento("DOC-1", "2026-11-24", "09:00", "10:30", "CONSULTA", "Desc");
            servicioFalso.eventoADevolver = new ResultadoEventoAgenda("EV-1", "DOC-1", LocalDate.of(2026, 11, 24),
                    LocalTime.of(9, 0), LocalTime.of(10, 30), TipoEvento.CONSULTA, "Desc");

            // Ejecutar
            RespuestaAgendaDiaria resp = controlador.crear("ADMIN-1", form);

            // Comprobar
            assertTrue(resp.esCorrecta());
            assertEquals("EV-1", resp.evento().id());
            assertEquals("DOC-1", servicioFalso.ultimoDatosCrear.idDoctor());
            assertEquals(LocalTime.of(9, 0), servicioFalso.ultimoDatosCrear.horaInicio());
        }

        @Test
        @DisplayName("Modificar evento con formulario válido")
        void modificarValido() {
            // Preparar
            FormularioEvento form = new FormularioEvento("DOC-1", "2026-11-24", "11:00", "12:00", "GUARDIA", "Guardia");
            servicioFalso.eventoADevolver = new ResultadoEventoAgenda("EV-1", "DOC-1", LocalDate.of(2026, 11, 24),
                    LocalTime.of(11, 0), LocalTime.of(12, 0), TipoEvento.GUARDIA, "Guardia");

            // Ejecutar
            RespuestaAgendaDiaria resp = controlador.modificar("ADMIN-1", "EV-1", form);

            // Comprobar
            assertTrue(resp.esCorrecta());
            assertEquals(TipoEvento.GUARDIA, resp.evento().tipo());
            assertEquals(LocalTime.of(11, 0), servicioFalso.ultimoDatosModificar.nuevaHoraInicio());
        }

        @Test
        @DisplayName("Consultar evento individual por ID")
        void consultarEvento() {
            // Preparar
            servicioFalso.eventoADevolver = new ResultadoEventoAgenda("EV-1", "DOC-1", LocalDate.of(2026, 11, 24),
                    LocalTime.of(9, 0), LocalTime.of(10, 0), TipoEvento.CONSULTA, "Desc");

            // Ejecutar
            RespuestaAgendaDiaria resp = controlador.consultarEvento("ADMIN-1", "EV-1");

            // Comprobar
            assertTrue(resp.esCorrecta());
            assertEquals("EV-1", resp.evento().id());
        }
    }

    @Nested
    @DisplayName("Traducción de excepciones del servidor")
    class TraduccionExcepciones {

        @Test
        @DisplayName("SecurityException se traduce a PERMISOS")
        void errorPermisos() {
            // Preparar
            servicioFalso.lanzar = new SecurityException("Sin credencial administrativo");

            // Ejecutar
            RespuestaAgendaDiaria resp = controlador.consultar("NO-ADMIN", "DOC-1", "2026-11-24");

            // Comprobar
            assertFalse(resp.esCorrecta());
            assertEquals(TipoError.PERMISOS, resp.error());
            assertTrue(resp.mensajeError().contains("Sin credencial"));
        }

        @Test
        @DisplayName("IllegalArgumentException se traduce a VALIDACION")
        void errorValidacion() {
            // Preparar
            servicioFalso.lanzar = new IllegalArgumentException("Fecha obligatoria");

            // Ejecutar
            RespuestaAgendaDiaria resp = controlador.consultar("ADMIN-1", "DOC-1", null);

            // Comprobar
            assertFalse(resp.esCorrecta());
            assertEquals(TipoError.VALIDACION, resp.error());
        }

        @Test
        @DisplayName("IllegalStateException se traduce a CONFLICTO")
        void errorConflicto() {
            // Preparar
            servicioFalso.lanzar = new IllegalStateException("Conflicto de solapamiento");

            // Ejecutar
            RespuestaAgendaDiaria resp = controlador.crear("ADMIN-1", new FormularioEvento("D", "2026-11-24", "09:00", "10:00", "CONSULTA", ""));

            // Comprobar
            assertFalse(resp.esCorrecta());
            assertEquals(TipoError.CONFLICTO, resp.error());
            assertTrue(resp.mensajeError().contains("solapamiento"));
        }

        @Test
        @DisplayName("Formulario nulo devuelve error de VALIDACION directo")
        void formularioNulo() {
            RespuestaAgendaDiaria r1 = controlador.crear("ADMIN-1", null);
            RespuestaAgendaDiaria r2 = controlador.modificar("ADMIN-1", "EV-1", null);

            assertEquals(TipoError.VALIDACION, r1.error());
            assertEquals(TipoError.VALIDACION, r2.error());
        }
    }

    private static class ServicioFalso implements IGestionAgendaDiariaService {
        RuntimeException lanzar;
        List<ResultadoEventoAgenda> eventosADevolver = new ArrayList<>();
        ResultadoEventoAgenda eventoADevolver;
        DatosCrearEvento ultimoDatosCrear;
        DatosModificarEvento ultimoDatosModificar;

        @Override
        public List<ResultadoEventoAgenda> consultarAgendaDiaria(String idAdministrativo, String idDoctor, LocalDate fecha) {
            if (lanzar != null) throw lanzar;
            return eventosADevolver;
        }

        @Override
        public ResultadoEventoAgenda crearEvento(String idAdministrativo, DatosCrearEvento datos) {
            if (lanzar != null) throw lanzar;
            this.ultimoDatosCrear = datos;
            return eventoADevolver;
        }

        @Override
        public ResultadoEventoAgenda modificarEvento(String idAdministrativo, DatosModificarEvento datos) {
            if (lanzar != null) throw lanzar;
            this.ultimoDatosModificar = datos;
            return eventoADevolver;
        }

        @Override
        public ResultadoEventoAgenda consultarEvento(String idAdministrativo, String idEvento) {
            if (lanzar != null) throw lanzar;
            return eventoADevolver;
        }
    }
}

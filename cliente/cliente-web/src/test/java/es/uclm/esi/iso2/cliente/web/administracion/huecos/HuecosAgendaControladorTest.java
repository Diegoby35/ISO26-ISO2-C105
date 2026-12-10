package es.uclm.esi.iso2.cliente.web.administracion.huecos;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.huecos.RespuestaHuecosAgenda.TipoError;
import es.uclm.esi.iso2.servidor.administracion.huecos.DatosAsignarHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.EntradaEsperandoHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.HuecoDisponible;
import es.uclm.esi.iso2.servidor.administracion.huecos.IGestionHuecosAgendaService;
import es.uclm.esi.iso2.servidor.administracion.huecos.ResultadoAsignacionHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.ResultadoHuecosAgenda;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

@DisplayName("CU30 cliente - Controlador de gestión de huecos")
class HuecosAgendaControladorTest {

    private ServicioFalso servicioFalso;
    private HuecosAgendaControlador controlador;

    @BeforeEach
    void setUp() {
        servicioFalso = new ServicioFalso();
        controlador = new HuecosAgendaControlador(servicioFalso);
    }

    @Nested
    @DisplayName("Conversiones de entrada y llamadas correctas (CE, VL)")
    class LlamadasCorrectas {

        @Test
        @DisplayName("Consultar convierte modalidad válida e inválida/vacía a null")
        void consultarConvierteModalidad() {
            // Preparar
            HuecoDisponible hueco = new HuecoDisponible("AG-1", "SALA-1", Modalidad.RADIOGRAFIA,
                    LocalDate.of(2026, 12, 11), LocalTime.of(9, 0), 30, true, List.of());
            EntradaEsperandoHueco entrada = new EntradaEsperandoHueco("LE-1", "PAC-1", "SOL-1", "RX-TORAX",
                    Modalidad.RADIOGRAFIA, Prioridad.URGENTE, LocalDateTime.of(2026, 12, 10, 10, 0), "");
            servicioFalso.consultaADevolver = new ResultadoHuecosAgenda(List.of(hueco), List.of(entrada));

            // Ejecutar
            RespuestaHuecosAgenda respValida = controlador.consultar("ADMVO-1", "radiografia");
            controlador.consultar("ADMVO-1", "MODALIDAD_INEXISTENTE");

            // Comprobar
            assertAll(
                    () -> assertTrue(respValida.esCorrecta()),
                    () -> assertEquals(1, respValida.consulta().huecos().size()),
                    () -> assertNull(servicioFalso.ultimaModalidad));
        }

        @Test
        @DisplayName("Asignar convierte hora válida, limpia textos y convierte hora inválida a null")
        void asignarConvierteDatos() {
            // Preparar
            servicioFalso.asignacionADevolver = new ResultadoAsignacionHueco(
                    "CITA-1", "AG-1", "SALA-1", LocalDateTime.of(2026, 12, 11, 9, 0),
                    "LE-1", "PAC-1", "SOL-1", "Asignado");

            // Ejecutar
            RespuestaHuecosAgenda ok = controlador.asignar("ADMVO-1", " AG-1 ", "09:00", " LE-1 ");
            ModalidadDummy();
            controlador.asignar("ADMVO-1", " ", "hora-mal", "  ");

            // Comprobar
            assertAll(
                    () -> assertTrue(ok.esCorrecta()),
                    () -> assertEquals("CITA-1", ok.asignacion().idCita()),
                    () -> assertNull(servicioFalso.ultimoAsignar.idAgenda()),
                    () -> assertNull(servicioFalso.ultimoAsignar.hora()),
                    () -> assertNull(servicioFalso.ultimoAsignar.idEntrada()));
        }

        private void ModalidadDummy() {
            assertEquals("AG-1", servicioFalso.ultimoAsignar.idAgenda());
            assertEquals(LocalTime.of(9, 0), servicioFalso.ultimoAsignar.hora());
            assertEquals("LE-1", servicioFalso.ultimoAsignar.idEntrada());
        }
    }

    @Nested
    @DisplayName("Traducción de excepciones del servidor (ERR)")
    class TraduccionErrores {

        @Test
        @DisplayName("Traduce SecurityException, IllegalArgumentException e IllegalStateException")
        void traduceExcepciones() {
            servicioFalso.lanzar = new SecurityException("Sin permisos");
            RespuestaHuecosAgenda perm = controlador.consultar("MED-1", null);

            servicioFalso.lanzar = new IllegalArgumentException("Datos inválidos");
            RespuestaHuecosAgenda val = controlador.asignar("ADMVO-1", null, null, null);

            servicioFalso.lanzar = new IllegalStateException("Hueco ocupado");
            RespuestaHuecosAgenda conf = controlador.asignar("ADMVO-1", "AG-1", "09:00", "LE-1");

            assertAll(
                    () -> assertEquals(TipoError.PERMISOS, perm.error()),
                    () -> assertEquals(TipoError.VALIDACION, val.error()),
                    () -> assertEquals(TipoError.CONFLICTO, conf.error()));
        }
    }

    private static class ServicioFalso implements IGestionHuecosAgendaService {
        RuntimeException lanzar;
        ResultadoHuecosAgenda consultaADevolver = new ResultadoHuecosAgenda(List.of(), List.of());
        ResultadoAsignacionHueco asignacionADevolver;
        Modalidad ultimaModalidad;
        DatosAsignarHueco ultimoAsignar;

        @Override
        public ResultadoHuecosAgenda consultarHuecosDisponibles(String idAdministrativo, Modalidad modalidadFiltro) {
            this.ultimaModalidad = modalidadFiltro;
            if (lanzar != null) throw lanzar;
            return consultaADevolver;
        }

        @Override
        public ResultadoAsignacionHueco asignarHueco(String idAdministrativo, DatosAsignarHueco datos) {
            this.ultimoAsignar = datos;
            if (lanzar != null) throw lanzar;
            return asignacionADevolver;
        }
    }
}

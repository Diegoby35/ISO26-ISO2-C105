package es.uclm.esi.iso2.cliente.web.administracion.listaespera;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.listaespera.RespuestaListaEspera.TipoError;
import es.uclm.esi.iso2.servidor.administracion.listaespera.DatosAltaListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.DatosFiltroListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.IGestionListaEsperaService;
import es.uclm.esi.iso2.servidor.administracion.listaespera.ResultadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.ResultadoListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.EstadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

@DisplayName("CU28 cliente - Controlador de lista de espera")
class ListaEsperaControladorTest {

    private ServicioFalso servicioFalso;
    private ListaEsperaControlador controlador;

    @BeforeEach
    void setUp() {
        servicioFalso = new ServicioFalso();
        controlador = new ListaEsperaControlador(servicioFalso);
    }

    @Nested
    @DisplayName("Llamadas correctas y conversiones de entrada (CE, VL)")
    class LlamadasCorrectas {

        @Test
        @DisplayName("Consultar lista convierte filtros vacíos e inválidos a null")
        void consultarConvierteFiltros() {
            // Preparar
            ResultadoEntradaListaEspera entrada = new ResultadoEntradaListaEspera(
                    "LE-1", "PAC-1", "SOL-1", "RX-TORAX", Prioridad.URGENTE, "Obs",
                    LocalDateTime.of(2026, 11, 29, 10, 0), EstadoEntradaListaEspera.ACTIVA, true, null);
            servicioFalso.listaADevolver = new ResultadoListaEspera(List.of(entrada));

            // Ejecutar
            RespuestaListaEspera resp = controlador.consultar("ADMVO-1", " PAC-1 ", " ", "PRIORIDAD_INVALIDA");

            // Comprobar
            assertAll(
                    () -> assertTrue(resp.esCorrecta()),
                    () -> assertEquals(1, resp.lista().entradas().size()),
                    () -> assertEquals("PAC-1", servicioFalso.ultimoFiltro.idPaciente()),
                    () -> assertNull(servicioFalso.ultimoFiltro.codigoTipoPrueba()),
                    () -> assertNull(servicioFalso.ultimoFiltro.prioridad()));
        }

        @Test
        @DisplayName("Añadir entrada envía DTO limpio al servicio")
        void anadirEntradaValida() {
            // Preparar
            FormularioListaEspera form = new FormularioListaEspera(" PAC-1 ", " SOL-1 ", "preferente", "  Urgencia leve ");
            servicioFalso.entradaADevolver = new ResultadoEntradaListaEspera(
                    "LE-2", "PAC-1", "SOL-1", "RX-TORAX", Prioridad.PREFERENTE, "Urgencia leve",
                    LocalDateTime.of(2026, 11, 29, 10, 0), EstadoEntradaListaEspera.ACTIVA, true, "Añadida");

            // Ejecutar
            RespuestaListaEspera resp = controlador.anadir("ADMVO-1", form);

            // Comprobar
            assertAll(
                    () -> assertTrue(resp.esCorrecta()),
                    () -> assertEquals("LE-2", resp.entrada().idEntrada()),
                    () -> assertEquals("PAC-1", servicioFalso.ultimoAlta.idPaciente()),
                    () -> assertEquals("SOL-1", servicioFalso.ultimoAlta.idSolicitud()),
                    () -> assertEquals(Prioridad.PREFERENTE, servicioFalso.ultimoAlta.prioridad()),
                    () -> assertEquals("Urgencia leve", servicioFalso.ultimoAlta.observaciones()));
        }

        @Test
        @DisplayName("Retirar entrada delega el identificador al servicio")
        void retirarEntrada() {
            // Preparar
            servicioFalso.entradaADevolver = new ResultadoEntradaListaEspera(
                    "LE-1", "PAC-1", "SOL-1", "RX-TORAX", Prioridad.ORDINARIA, "",
                    LocalDateTime.of(2026, 11, 29, 10, 0), EstadoEntradaListaEspera.RETIRADA, false, "Retirada");

            // Ejecutar
            RespuestaListaEspera resp = controlador.retirar("ADMVO-1", " LE-1 ");

            // Comprobar
            assertAll(
                    () -> assertTrue(resp.esCorrecta()),
                    () -> assertEquals("LE-1", servicioFalso.ultimoIdRetirada),
                    () -> assertFalse(resp.entrada().retirable()));
        }

        @Test
        @DisplayName("CU29: Modificar prioridad convierte prioridad y limpia id y motivo")
        void modificarPrioridad() {
            // Preparar
            servicioFalso.entradaADevolver = new ResultadoEntradaListaEspera(
                    "LE-1", "PAC-1", "SOL-1", "RX-TORAX", Prioridad.URGENTE, "Empeoramiento",
                    LocalDateTime.of(2026, 11, 29, 10, 0), EstadoEntradaListaEspera.ACTIVA, true, "Prioridad modificada");

            // Ejecutar
            RespuestaListaEspera resp = controlador.modificarPrioridad("ADMVO-1", " LE-1 ", "urgente", " Empeoramiento ");
            controlador.modificarPrioridad("ADMVO-1", " ", "NO_VALIDA", " ");

            // Comprobar
            assertAll(
                    () -> assertTrue(resp.esCorrecta()),
                    () -> assertEquals(Prioridad.URGENTE, resp.entrada().prioridad()),
                    () -> assertNull(servicioFalso.ultimoIdPrioridad),
                    () -> assertNull(servicioFalso.ultimaPrioridad),
                    () -> assertNull(servicioFalso.ultimoMotivo));
        }
    }

    @Nested
    @DisplayName("Traducción de excepciones del servidor (ERR)")
    class TraduccionErrores {

        @Test
        @DisplayName("SecurityException se traduce a TipoError.PERMISOS")
        void errorPermisos() {
            // Preparar
            servicioFalso.lanzar = new SecurityException("Sin permisos administrativos");

            // Ejecutar
            RespuestaListaEspera resp = controlador.consultar("MED-1", null, null, null);

            // Comprobar
            assertAll(
                    () -> assertFalse(resp.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, resp.error()),
                    () -> assertTrue(resp.mensajeError().contains("Sin permisos")));
        }

        @Test
        @DisplayName("IllegalArgumentException se traduce a TipoError.VALIDACION")
        void errorValidacion() {
            // Preparar
            servicioFalso.lanzar = new IllegalArgumentException("Falta paciente");

            // Ejecutar
            RespuestaListaEspera resp = controlador.anadir("ADMVO-1", FormularioListaEspera.vacio());

            // Comprobar
            assertAll(
                    () -> assertFalse(resp.esCorrecta()),
                    () -> assertEquals(TipoError.VALIDACION, resp.error()));
        }

        @Test
        @DisplayName("IllegalStateException se traduce a TipoError.CONFLICTO")
        void errorConflicto() {
            // Preparar
            servicioFalso.lanzar = new IllegalStateException("Ya está en lista de espera");

            // Ejecutar
            RespuestaListaEspera resp = controlador.retirar("ADMVO-1", "LE-1");

            // Comprobar
            assertAll(
                    () -> assertFalse(resp.esCorrecta()),
                    () -> assertEquals(TipoError.CONFLICTO, resp.error()));
        }

        @Test
        @DisplayName("Formulario nulo devuelve VALIDACION sin llamar al servicio")
        void formularioNulo() {
            // Ejecutar
            RespuestaListaEspera resp = controlador.anadir("ADMVO-1", null);

            // Comprobar
            assertAll(
                    () -> assertFalse(resp.esCorrecta()),
                    () -> assertEquals(TipoError.VALIDACION, resp.error()));
        }
    }

    private static class ServicioFalso implements IGestionListaEsperaService {
        RuntimeException lanzar;
        ResultadoListaEspera listaADevolver = new ResultadoListaEspera(List.of());
        ResultadoEntradaListaEspera entradaADevolver;
        DatosFiltroListaEspera ultimoFiltro;
        DatosAltaListaEspera ultimoAlta;
        String ultimoIdRetirada;
        String ultimoIdPrioridad;
        Prioridad ultimaPrioridad;
        String ultimoMotivo;

        @Override
        public ResultadoListaEspera consultarListaEspera(String idAdministrativo, DatosFiltroListaEspera filtro) {
            this.ultimoFiltro = filtro;
            if (lanzar != null) throw lanzar;
            return listaADevolver;
        }

        @Override
        public ResultadoEntradaListaEspera anadirEntrada(String idAdministrativo, DatosAltaListaEspera datos) {
            this.ultimoAlta = datos;
            if (lanzar != null) throw lanzar;
            return entradaADevolver;
        }

        @Override
        public ResultadoEntradaListaEspera retirarEntrada(String idAdministrativo, String idEntrada) {
            this.ultimoIdRetirada = idEntrada;
            if (lanzar != null) throw lanzar;
            return entradaADevolver;
        }

        @Override
        public ResultadoEntradaListaEspera modificarPrioridad(String idAdministrativo, String idEntrada,
                                                              Prioridad nuevaPrioridad, String motivoCambio) {
            this.ultimoIdPrioridad = idEntrada;
            this.ultimaPrioridad = nuevaPrioridad;
            this.ultimoMotivo = motivoCambio;
            if (lanzar != null) throw lanzar;
            return entradaADevolver;
        }
    }
}

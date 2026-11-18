package es.uclm.esi.iso2.cliente.web.medico.agendas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.agendas.RespuestaAgenda.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.medico.agendas.DatosConsultaAgendas;
import es.uclm.esi.iso2.servidor.medico.agendas.IConsultaAgendasService;
import es.uclm.esi.iso2.servidor.medico.agendas.ResultadoConsultaAgendas;

/**
 * Tests del controlador del CU17 en el cliente web (sub-issue #109), casos W01 a W06b del diseño de
 * pruebas. Solo JUnit Jupiter: el servicio del servidor se sustituye por un doble escrito a mano.
 */
@DisplayName("CU17 cliente - Controlador de la consulta de agendas")
class ConsultaAgendasControladorTest {

    private static final ResultadoConsultaAgendas RESULTADO = new ResultadoConsultaAgendas(List.of());

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IConsultaAgendasService {
        String ultimoMedico;
        DatosConsultaAgendas ultimosDatos;
        RuntimeException errorALanzar;

        @Override
        public ResultadoConsultaAgendas consultarAgendas(String idMedico, DatosConsultaAgendas datos) {
            ultimoMedico = idMedico;
            ultimosDatos = datos;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return RESULTADO;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final ConsultaAgendasControlador controlador = new ConsultaAgendasControlador(servicio);

    private static FormularioConsultaAgendas filtros(String desde, String hasta, String modalidad) {
        return new FormularioConsultaAgendas("MED-1", desde, hasta, modalidad, null, null);
    }

    @Nested
    @DisplayName("Conversión de los filtros y llamada al servidor")
    class Conversion {

        @Test
        @DisplayName("W01: un formulario vacío llama al servidor sin filtros y devuelve su resultado")
        void sinFiltros() {
            // Ejecutar
            RespuestaConsultaAgendas respuesta = controlador.consultar(
                    FormularioConsultaAgendas.desdeCampos(Map.of("idMedico", "MED-1")));
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(RESULTADO, respuesta.resultado()),
                    () -> assertEquals("MED-1", servicio.ultimoMedico),
                    () -> assertEquals(DatosConsultaAgendas.sinFiltros(), servicio.ultimosDatos));
        }

        @Test
        @DisplayName("W02: las fechas se convierten a LocalDate y la modalidad, sin distinguir mayúsculas")
        void conversionCorrecta() {
            // Ejecutar
            controlador.consultar(new FormularioConsultaAgendas("MED-1", " 2026-11-20 ", "2026-11-30", "tac",
                    "TAC-ABD", "TAC-1"));
            // Comprobar
            assertEquals(new DatosConsultaAgendas(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 30),
                    Modalidad.TAC, "TAC-ABD", "TAC-1"), servicio.ultimosDatos);
        }

        @Test
        @DisplayName("W03: una fecha mal escrita o imposible se envía como null y decide el servidor")
        void fechaNoReconocida() {
            // Ejecutar
            controlador.consultar(filtros("20/11/2026", "2026-13-01", null));
            // Comprobar
            assertAll(
                    () -> assertNull(servicio.ultimosDatos.desde()),
                    () -> assertNull(servicio.ultimosDatos.hasta()));
        }

        @Test
        @DisplayName("W04: una modalidad que no existe o en blanco se envía como null (sin filtro)")
        void modalidadNoReconocida() {
            // Ejecutar y comprobar
            controlador.consultar(filtros(null, null, "rayos"));
            assertNull(servicio.ultimosDatos.modalidad());
            controlador.consultar(filtros(" ", "", " "));
            assertEquals(DatosConsultaAgendas.sinFiltros(), servicio.ultimosDatos);
        }
    }

    @Nested
    @DisplayName("Traducción de errores del servidor")
    class Errores {

        @Test
        @DisplayName("W05, W06 y W06b: cada excepción se traduce a su tipo de error con el mismo mensaje")
        void traduceErrores() {
            // Preparar y ejecutar
            servicio.errorALanzar = new SecurityException("Sin permiso");
            RespuestaConsultaAgendas permisos = controlador.consultar(filtros(null, null, null));
            servicio.errorALanzar = new IllegalArgumentException("Fecha anterior a hoy");
            RespuestaConsultaAgendas validacion = controlador.consultar(filtros(null, null, null));
            servicio.errorALanzar = new IllegalStateException("Estado incoherente");
            RespuestaConsultaAgendas conflicto = controlador.consultar(filtros(null, null, null));
            // Comprobar
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.tipoError()),
                    () -> assertEquals("Sin permiso", permisos.mensaje()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.tipoError()),
                    () -> assertEquals("Fecha anterior a hoy", validacion.mensaje()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.tipoError()),
                    () -> assertNull(conflicto.resultado()));
        }

        @Test
        @DisplayName("ERR: el controlador exige un servicio y la respuesta, un resultado o un tipo de error")
        void argumentosObligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new ConsultaAgendasControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaConsultaAgendas.error(null, "x")),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaConsultaAgendas.correcta(null)));
        }
    }
}

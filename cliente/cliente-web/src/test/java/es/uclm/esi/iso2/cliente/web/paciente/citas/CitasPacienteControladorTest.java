package es.uclm.esi.iso2.cliente.web.paciente.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.cliente.web.paciente.citas.RespuestaCitasPaciente.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.citas.FiltroCitas;
import es.uclm.esi.iso2.servidor.paciente.citas.IConsultaCitasPacienteService;
import es.uclm.esi.iso2.servidor.paciente.citas.ResultadoCitasProgramadas;

/**
 * Tests del controlador del CU01 en el cliente web (sub-issue #77). Solo JUnit Jupiter: el servicio del servidor
 * se sustituye por un doble escrito a mano que guarda lo que recibe.
 */
@DisplayName("CU01 cliente - Controlador de citas del paciente")
class CitasPacienteControladorTest {

    private static final ResultadoCitasProgramadas CITAS = new ResultadoCitasProgramadas("PAC-3", List.of(), List.of(), List.of());

    /** Doble del servicio: guarda el último paciente y filtro y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IConsultaCitasPacienteService {
        String ultimoPaciente;
        FiltroCitas ultimoFiltro;
        RuntimeException errorALanzar;

        @Override
        public ResultadoCitasProgramadas consultarCitas(String idPaciente, FiltroCitas filtro) {
            ultimoPaciente = idPaciente;
            ultimoFiltro = filtro;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return CITAS;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final CitasPacienteControlador controlador = new CitasPacienteControlador(servicio);

    @Test
    @DisplayName("CE: convierte los filtros escritos y devuelve las citas")
    void convierteLosFiltros() {
        // Ejecutar
        RespuestaCitasPaciente respuesta = controlador.consultar("PAC-3", "2026-12-01", " 2026-12-31 ",
                "PRUEBA_DIAGNOSTICA", "REALIZADA");
        // Comprobar
        assertAll(
                () -> assertEquals("PAC-3", servicio.ultimoPaciente),
                () -> assertEquals(new FiltroCitas(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31),
                        TipoCita.PRUEBA_DIAGNOSTICA, EstadoCita.REALIZADA), servicio.ultimoFiltro),
                () -> assertSame(CITAS, respuesta.citas()),
                () -> assertTrue(respuesta.esCorrecta()),
                () -> assertNull(respuesta.tipoError()));
    }

    @ParameterizedTest(name = "desde \"{0}\", tipo \"{1}\", estado \"{2}\"")
    @CsvSource(value = {"NULO,NULO,NULO", "'',' ',''", "31/12/2026,consulta,ANULADA", "2026-13-01,OTRO,X"},
            nullValues = "NULO")
    @DisplayName("ERR: un filtro vacío o que no se entiende se envía como null (sin ese filtro)")
    void filtrosNoReconocidos(String desde, String tipo, String estado) {
        // Ejecutar
        controlador.consultar("PAC-3", desde, desde, tipo, estado);
        // Comprobar
        assertEquals(FiltroCitas.todas(), servicio.ultimoFiltro);
    }

    @Test
    @DisplayName("ERR: los permisos y los datos se traducen a su tipo de error con su mensaje")
    void errores() {
        // Ejecutar
        servicio.errorALanzar = new SecurityException("Sin permiso");
        RespuestaCitasPaciente permisos = controlador.consultar("MED-1", null, null, null, null);
        servicio.errorALanzar = new IllegalArgumentException("Fechas al revés");
        RespuestaCitasPaciente datos = controlador.consultar("PAC-3", "2026-12-31", "2026-12-01", null, null);
        // Comprobar
        assertAll(
                () -> assertEquals(TipoError.PERMISOS, permisos.tipoError()),
                () -> assertEquals("Sin permiso", permisos.mensaje()),
                () -> assertFalse(permisos.esCorrecta()),
                () -> assertEquals(TipoError.VALIDACION, datos.tipoError()),
                () -> assertEquals("Fechas al revés", datos.mensaje()),
                () -> assertNull(datos.citas()));
    }

    @Test
    @DisplayName("ERR: otra excepción no se oculta")
    void otraExcepcion() {
        // Preparar
        servicio.errorALanzar = new IllegalStateException("Inesperada");
        // Ejecutar y comprobar
        assertThrows(IllegalStateException.class, () -> controlador.consultar("PAC-3", null, null, null, null));
    }

    @Test
    @DisplayName("ERR: el controlador necesita su servicio y una respuesta necesita sus citas o su tipo de error")
    void nulos() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new CitasPacienteControlador(null)),
                () -> assertThrows(NullPointerException.class, () -> RespuestaCitasPaciente.correcta(null)),
                () -> assertThrows(NullPointerException.class, () -> RespuestaCitasPaciente.error(null, "x")));
    }
}

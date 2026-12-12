package es.uclm.esi.iso2.cliente.web.paciente.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.paciente.seguimiento.RespuestaPlanSeguimiento.TipoError;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.IPlanSeguimientoService;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.ResultadoPlanSeguimiento;

@DisplayName("CU10 cliente - Controlador del plan de seguimiento")
class PlanSeguimientoControladorTest {

    /** Doble del servicio escrito a mano: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements IPlanSeguimientoService {
        String ultimoPaciente = "SIN-LLAMAR";
        RuntimeException error;
        final ResultadoPlanSeguimiento plan = new ResultadoPlanSeguimiento("PAC-3", List.of());

        @Override
        public ResultadoPlanSeguimiento consultarPlan(String idPaciente) {
            ultimoPaciente = idPaciente;
            if (error != null) {
                throw error;
            }
            return plan;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final PlanSeguimientoControlador controlador = new PlanSeguimientoControlador(servicio);

    @Test
    @DisplayName("CE: pasa el paciente sin espacios al servidor y devuelve su plan")
    void consultaCorrecta() {
        // Ejecutar
        RespuestaPlanSeguimiento respuesta = controlador.consultarPlan("  PAC-3 ");
        // Comprobar
        assertAll(
                () -> assertTrue(respuesta.esCorrecta()),
                () -> assertSame(servicio.plan, respuesta.plan()),
                () -> assertEquals("PAC-3", servicio.ultimoPaciente),
                () -> assertNull(respuesta.error()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("VL: un paciente vacío se envía como null y lo decide el servidor")
    void pacienteVacio(String paciente) {
        // Ejecutar
        controlador.consultarPlan(paciente);
        // Comprobar
        assertNull(servicio.ultimoPaciente);
    }

    @Test
    @DisplayName("ERR: cada excepción estándar del servidor se traduce a su tipo de error sin romper la página")
    void traduccionDeErrores() {
        // Preparar y ejecutar
        servicio.error = new SecurityException("Sin permiso");
        RespuestaPlanSeguimiento permisos = controlador.consultarPlan("MED-1");
        servicio.error = new IllegalArgumentException("Dato");
        RespuestaPlanSeguimiento validacion = controlador.consultarPlan("PAC-3");
        servicio.error = new IllegalStateException("Estado");
        RespuestaPlanSeguimiento conflicto = controlador.consultarPlan("PAC-3");
        // Comprobar
        assertAll(
                () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                () -> assertEquals("Sin permiso", permisos.mensajeError()),
                () -> assertFalse(permisos.esCorrecta()),
                () -> assertNull(permisos.plan()),
                () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                () -> assertEquals(TipoError.CONFLICTO, conflicto.error()));
    }

    @Test
    @DisplayName("ERR: el controlador exige el servicio y una respuesta de error sin mensaje queda vacía")
    void contrato() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("El servicio del plan de seguimiento es obligatorio",
                        assertThrows(NullPointerException.class, () -> new PlanSeguimientoControlador(null)).getMessage()),
                () -> assertEquals("El plan es obligatorio",
                        assertThrows(NullPointerException.class, () -> RespuestaPlanSeguimiento.conPlan(null)).getMessage()),
                () -> assertEquals("El tipo de error es obligatorio", assertThrows(NullPointerException.class,
                        () -> RespuestaPlanSeguimiento.error(null, "x")).getMessage()),
                () -> assertEquals("", RespuestaPlanSeguimiento.error(TipoError.CONFLICTO, null).mensajeError()));
    }
}

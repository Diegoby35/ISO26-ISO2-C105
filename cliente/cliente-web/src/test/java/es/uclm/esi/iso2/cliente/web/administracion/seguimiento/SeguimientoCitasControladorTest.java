package es.uclm.esi.iso2.cliente.web.administracion.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.seguimiento.RespuestaSeguimientoCitas.TipoError;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.IGeneracionCitasSeguimientoService;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoGeneracionSeguimiento;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoNecesidadesCita;

@DisplayName("CU13 cliente - Controlador de citas de seguimiento")
class SeguimientoCitasControladorTest {

    /** Doble del servicio: guarda el último usuario y lanza lo que se le indique. */
    private static final class ServicioFalso implements IGeneracionCitasSeguimientoService {
        String ultimoUsuario = "(sin llamada)";
        RuntimeException fallo;

        @Override
        public ResultadoGeneracionSeguimiento generarNecesidadesVencidas() {
            return new ResultadoGeneracionSeguimiento(0, 0, List.of());
        }

        @Override
        public ResultadoGeneracionSeguimiento generarAhora(String idAdministrativo) {
            ultimoUsuario = idAdministrativo;
            lanzarSiToca();
            return new ResultadoGeneracionSeguimiento(2, 1, List.of());
        }

        @Override
        public ResultadoNecesidadesCita consultarPendientes(String idAdministrativo) {
            ultimoUsuario = idAdministrativo;
            lanzarSiToca();
            return new ResultadoNecesidadesCita(List.of());
        }

        private void lanzarSiToca() {
            if (fallo != null) {
                throw fallo;
            }
        }
    }

    @Test
    @DisplayName("Consultar y generar pasan el usuario recortado al servicio y devuelven su resultado")
    void correcto() {
        ServicioFalso servicio = new ServicioFalso();
        SeguimientoCitasControlador controlador = new SeguimientoCitasControlador(servicio);

        RespuestaSeguimientoCitas consulta = controlador.consultarPendientes(" ADMVO-1 ");
        RespuestaSeguimientoCitas generacion = controlador.generarAhora("ADMVO-1");

        assertAll(
                () -> assertTrue(consulta.esCorrecta()),
                () -> assertTrue(consulta.pendientes().necesidades().isEmpty()),
                () -> assertTrue(generacion.esCorrecta()),
                () -> assertEquals(2, generacion.generacion().prescripcionesEvaluadas()),
                () -> assertEquals("ADMVO-1", servicio.ultimoUsuario));
    }

    @Test
    @DisplayName("ERR: un usuario vacío se envía como null y el servidor decide")
    void usuarioVacio() {
        ServicioFalso servicio = new ServicioFalso();

        new SeguimientoCitasControlador(servicio).consultarPendientes("  ");

        assertNull(servicio.ultimoUsuario);
    }

    @Test
    @DisplayName("Cada excepción estándar se traduce a su TipoError")
    void excepciones() {
        assertAll(
                () -> assertEquals(TipoError.PERMISOS, con(new SecurityException("no")).error()),
                () -> assertEquals(TipoError.VALIDACION, con(new IllegalArgumentException("mal")).error()),
                () -> assertEquals(TipoError.CONFLICTO, con(new IllegalStateException("choca")).error()),
                () -> assertEquals("no", con(new SecurityException("no")).mensajeError()));
    }

    private static RespuestaSeguimientoCitas con(RuntimeException fallo) {
        ServicioFalso servicio = new ServicioFalso();
        servicio.fallo = fallo;
        return new SeguimientoCitasControlador(servicio).generarAhora("X");
    }

    @Test
    @DisplayName("ERR: el servicio es obligatorio y la respuesta de error pide tipo")
    void nulos() {
        Supplier<RespuestaSeguimientoCitas> sinTipo = () -> RespuestaSeguimientoCitas.error(null, "x");
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new SeguimientoCitasControlador(null)),
                () -> assertThrows(NullPointerException.class, sinTipo::get),
                () -> assertEquals("", RespuestaSeguimientoCitas.error(TipoError.CONFLICTO, null).mensajeError()));
    }
}

package es.uclm.esi.iso2.cliente.web.administracion.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.informes.RespuestaInformeOperativo.TipoError;
import es.uclm.esi.iso2.servidor.administracion.informes.DatosInformeOperativo;
import es.uclm.esi.iso2.servidor.administracion.informes.IInformesOperativosService;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo;

@DisplayName("CU31 cliente - Controlador de los informes operativos")
class InformesOperativosControladorTest {

    /** Doble del servicio escrito a mano: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements IInformesOperativosService {
        String ultimoUsuario;
        DatosInformeOperativo ultimosDatos;
        RuntimeException error;
        final ResultadoInformeOperativo informe = InformeDePrueba.informe();

        @Override
        public ResultadoInformeOperativo generarInforme(String idAdministrativo, DatosInformeOperativo datos) {
            ultimoUsuario = idAdministrativo;
            ultimosDatos = datos;
            if (error != null) {
                throw error;
            }
            return informe;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final InformesOperativosControlador controlador = new InformesOperativosControlador(servicio);

    @Test
    @DisplayName("CE: convierte las fechas del formulario y pasa los filtros sin espacios")
    void pasaFiltros() {
        // Ejecutar
        RespuestaInformeOperativo respuesta = controlador.generar(" ADMVO-1 ", "2026-12-01", " 2026-12-09 ", " MED-1",
                "ECO-ABD ");
        // Comprobar
        assertAll(
                () -> assertTrue(respuesta.esCorrecta()),
                () -> assertSame(servicio.informe, respuesta.informe()),
                () -> assertEquals("ADMVO-1", servicio.ultimoUsuario),
                () -> assertEquals(new DatosInformeOperativo(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 9), "MED-1",
                        "ECO-ABD"), servicio.ultimosDatos));
    }

    @Test
    @DisplayName("VL: vacíos y fechas con otro formato llegan al servidor como null, sin validarlos en el cliente")
    void vaciosANull() {
        // Ejecutar
        controlador.generar("  ", "09/12/2026", "", " ", null);
        // Comprobar
        assertAll(
                () -> assertNull(servicio.ultimoUsuario),
                () -> assertEquals(new DatosInformeOperativo(null, null, null, null), servicio.ultimosDatos));
    }

    @Test
    @DisplayName("ERR: traduce SecurityException, IllegalArgumentException e IllegalStateException")
    void traduccion() {
        // Ejecutar
        servicio.error = new SecurityException("Solo administrativos");
        RespuestaInformeOperativo permisos = controlador.generar("MED-1", "2026-12-01", "2026-12-09", null, null);
        servicio.error = new IllegalArgumentException("Periodo");
        RespuestaInformeOperativo validacion = controlador.generar("ADMVO-1", null, null, null, null);
        servicio.error = new IllegalStateException();
        RespuestaInformeOperativo conflicto = controlador.generar("ADMVO-1", "2026-12-01", "2026-12-09", null, null);
        // Comprobar
        assertAll(
                () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                () -> assertEquals("Solo administrativos", permisos.mensajeError()),
                () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                () -> assertEquals(TipoError.CONFLICTO, conflicto.error()),
                () -> assertEquals("", conflicto.mensajeError()),
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosControlador(null)));
    }
}

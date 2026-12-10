package es.uclm.esi.iso2.cliente.web.medico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.medico.estadisticas.RespuestaEstadisticasSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.estadisticas.DatosFiltroEstadisticas;
import es.uclm.esi.iso2.servidor.medico.estadisticas.IEstadisticasSolicitudesService;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

@DisplayName("CU22 cliente - Controlador de las estadísticas de solicitudes")
class EstadisticasSolicitudesControladorTest {

    /** Doble del servicio escrito a mano: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements IEstadisticasSolicitudesService {
        String ultimoUsuario;
        DatosFiltroEstadisticas ultimoFiltro;
        RuntimeException error;
        RuntimeException errorTipos;
        int llamadas;
        final ResultadoEstadisticasSolicitudes estadisticas = EstadisticasDePrueba.estadisticas();
        final List<TipoPrueba> tipos = List.of(
                new TipoPrueba("ECO-ABD", "Ecografía abdominal", Modalidad.ECOGRAFIA, RequisitosPrueba.ninguno()));

        @Override
        public ResultadoEstadisticasSolicitudes consultarEstadisticas(String idMedico, DatosFiltroEstadisticas filtro) {
            llamadas++;
            ultimoUsuario = idMedico;
            ultimoFiltro = filtro;
            if (error != null) {
                throw error;
            }
            return estadisticas;
        }

        @Override
        public List<TipoPrueba> tiposDePrueba() {
            if (errorTipos != null) {
                throw errorTipos;
            }
            return tipos;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final EstadisticasSolicitudesControlador controlador = new EstadisticasSolicitudesControlador(servicio);

    @Test
    @DisplayName("CE: convierte las fechas y la prioridad del formulario y pasa los filtros sin espacios")
    void pasaFiltros() {
        // Ejecutar
        RespuestaEstadisticasSolicitudes respuesta = controlador.consultar(" MED-1 ", "2026-12-01", " 2026-12-09 ",
                " ECO-ABD ", "urgente");

        // Comprobar
        assertAll(
                () -> assertTrue(respuesta.esCorrecta()),
                () -> assertSame(servicio.estadisticas, respuesta.estadisticas()),
                () -> assertEquals("MED-1", servicio.ultimoUsuario),
                () -> assertEquals(new DatosFiltroEstadisticas(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 9),
                        "ECO-ABD", Prioridad.URGENTE), servicio.ultimoFiltro));
    }

    @Test
    @DisplayName("VL: vacíos y fechas con otro formato llegan al servidor como null, sin validarlos en el cliente")
    void vaciosANull() {
        // Ejecutar
        controlador.consultar("  ", "01/12/2026", "", "", "  ");

        // Comprobar
        assertEquals(new DatosFiltroEstadisticas(null, null, null, null), servicio.ultimoFiltro);
        assertNull(servicio.ultimoUsuario);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ALTA", "1", "urgentisima"})
    @DisplayName("NV: una prioridad que no existe se rechaza sin llamar al servidor")
    void prioridadInvalida(String prioridad) {
        // Ejecutar
        RespuestaEstadisticasSolicitudes respuesta = controlador.consultar("MED-1", "2026-12-01", "2026-12-09", null,
                prioridad);

        // Comprobar
        assertAll(
                () -> assertEquals(TipoError.VALIDACION, respuesta.error()),
                () -> assertTrue(respuesta.mensajeError().contains("prioridad")),
                () -> assertEquals(0, servicio.llamadas));
    }

    @Test
    @DisplayName("ERR: traduce las excepciones del servidor a permisos, validación y conflicto")
    void traduceErrores() {
        // Ejecutar
        servicio.error = new SecurityException("Sin acceso");
        RespuestaEstadisticasSolicitudes permisos = controlador.consultar("X", "2026-12-01", "2026-12-09", null, null);
        servicio.error = new IllegalArgumentException("Periodo");
        RespuestaEstadisticasSolicitudes validacion = controlador.consultar("MED-1", null, null, null, null);
        servicio.error = new IllegalStateException("Conflicto");
        RespuestaEstadisticasSolicitudes conflicto = controlador.consultar("MED-1", null, null, null, null);

        // Comprobar
        assertAll(
                () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                () -> assertEquals("Sin acceso", permisos.mensajeError()),
                () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                () -> assertEquals(TipoError.CONFLICTO, conflicto.error()),
                () -> assertNull(conflicto.estadisticas()));
    }

    @Test
    @DisplayName("CE: los tipos del desplegable vienen del servidor; si falla, el desplegable queda vacío")
    void tiposDePrueba() {
        // Ejecutar
        List<TipoPrueba> tipos = controlador.tiposDePrueba();
        servicio.errorTipos = new IllegalStateException("Catálogo no disponible");
        List<TipoPrueba> sinCatalogo = controlador.tiposDePrueba();

        // Comprobar
        assertAll(() -> assertEquals(servicio.tipos, tipos), () -> assertTrue(sinCatalogo.isEmpty()));
    }

    @Test
    @DisplayName("NV: el servicio es obligatorio y la respuesta de error necesita su tipo")
    void obligatorios() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new EstadisticasSolicitudesControlador(null)),
                () -> assertThrows(NullPointerException.class,
                        () -> RespuestaEstadisticasSolicitudes.error(null, "x")),
                () -> assertThrows(NullPointerException.class, () -> RespuestaEstadisticasSolicitudes.correcta(null)),
                () -> assertEquals("", RespuestaEstadisticasSolicitudes.error(TipoError.CONFLICTO, null)
                        .mensajeError()));
    }
}

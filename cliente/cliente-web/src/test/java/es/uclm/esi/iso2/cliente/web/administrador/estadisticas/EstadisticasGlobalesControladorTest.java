package es.uclm.esi.iso2.cliente.web.administrador.estadisticas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administrador.estadisticas.RespuestaEstadisticasGlobales.TipoError;
import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.IEstadisticasGlobalesService;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales;

@DisplayName("CU37 cliente - Controlador de estadísticas globales")
class EstadisticasGlobalesControladorTest {

    private static final ResultadoEstadisticasGlobales VACIO = new ResultadoEstadisticasGlobales(
            LocalDate.of(2026, 12, 13), LocalDate.of(2026, 1, 1),
            List.of(new ResultadoEstadisticasGlobales.UsuariosPorRol(Rol.ADMINISTRADOR, 1, 100)),
            List.of(), List.of(), List.of(), List.of());

    private static final class ServicioFalso implements IEstadisticasGlobalesService {
        String ultimoAdministrador;
        RuntimeException errorALanzar;

        @Override
        public ResultadoEstadisticasGlobales consultarEstadisticas(String idAdministrador) {
            ultimoAdministrador = idAdministrador;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return VACIO;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final EstadisticasGlobalesControlador controlador = new EstadisticasGlobalesControlador(servicio);

    @Nested
    @DisplayName("Consulta del servidor")
    class Consulta {

        @Test
        @DisplayName("pasa el identificador de administrador y devuelve el resultado agregado")
        void consultar() {
            // Ejecutar
            RespuestaEstadisticasGlobales respuesta = controlador.consultar("ADMIN-1");

            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(VACIO, respuesta.resultado()),
                    () -> assertEquals("ADMIN-1", servicio.ultimoAdministrador));
        }
    }

    @Nested
    @DisplayName("Traducción de errores")
    class Errores {

        @Test
        @DisplayName("convierte las excepciones estándar en errores para la vista")
        void traduceErrores() {
            // Preparar y ejecutar
            servicio.errorALanzar = new SecurityException("No es administrador");
            RespuestaEstadisticasGlobales permisos = controlador.consultar("MED-1");
            servicio.errorALanzar = new IllegalArgumentException("Datos");
            RespuestaEstadisticasGlobales validacion = controlador.consultar("ADMIN-1");
            servicio.errorALanzar = new IllegalStateException("Conflicto");
            RespuestaEstadisticasGlobales conflicto = controlador.consultar("ADMIN-1");

            // Comprobar
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.tipoError()),
                    () -> assertEquals("No es administrador", permisos.mensaje()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.tipoError()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.tipoError()),
                    () -> assertFalse(conflicto.esCorrecta()));
        }
    }
}

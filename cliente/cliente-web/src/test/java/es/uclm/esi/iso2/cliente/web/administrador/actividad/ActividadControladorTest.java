package es.uclm.esi.iso2.cliente.web.administrador.actividad;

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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administrador.actividad.RespuestaActividad.TipoError;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.actividad.DatosConsultaActividad;
import es.uclm.esi.iso2.servidor.administrador.actividad.IAuditoriaSistemaService;
import es.uclm.esi.iso2.servidor.administrador.actividad.ResultadoActividad;

/**
 * Tests del controlador del CU34 en el cliente web (sub-issue #144). Solo JUnit Jupiter: el servicio del
 * servidor se sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU34 cliente - Controlador de la auditoría del sistema")
class ActividadControladorTest {

    private static final ResultadoActividad VACIO = new ResultadoActividad(null, null, null, null, List.of());

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IAuditoriaSistemaService {
        String ultimoAdministrador;
        DatosConsultaActividad ultimosDatos;
        RuntimeException errorALanzar;

        @Override
        public ResultadoActividad consultarEventos(String idAdministrador, DatosConsultaActividad datos) {
            ultimoAdministrador = idAdministrador;
            ultimosDatos = datos;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return VACIO;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final ActividadControlador controlador = new ActividadControlador(servicio);

    @Nested
    @DisplayName("Llamada al servidor")
    class Llamada {

        @Test
        @DisplayName("CE: pasa el administrador y los filtros convertidos, y devuelve el resultado")
        void consultaCorrecta() {
            // Ejecutar
            RespuestaActividad respuesta = controlador.consultar("ADMIN-1", "MED-1", " 2026-11-01 ", "2026-11-30",
                    " INICIO_SESION ");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(VACIO, respuesta.resultado()),
                    () -> assertEquals("ADMIN-1", servicio.ultimoAdministrador),
                    () -> assertEquals(new DatosConsultaActividad("MED-1", LocalDate.of(2026, 11, 1),
                            LocalDate.of(2026, 11, 30), TipoEventoSistema.INICIO_SESION), servicio.ultimosDatos));
        }

        @Test
        @DisplayName("ERR: fechas y tipos vacíos, nulos o no reconocidos se envían como null (sin filtrar)")
        void filtrosNoReconocidos() {
            // Ejecutar
            controlador.consultar("ADMIN-1", null, "01/11/2026", " ", "BORRADO");
            DatosConsultaActividad malEscritos = servicio.ultimosDatos;
            controlador.consultar("ADMIN-1", "", null, "2026-13-40", null);
            DatosConsultaActividad nulos = servicio.ultimosDatos;
            controlador.consultar("ADMIN-1", "", null, null, "  ");
            DatosConsultaActividad tipoEnBlanco = servicio.ultimosDatos;
            // Comprobar
            assertAll(
                    () -> assertNull(malEscritos.desde()),
                    () -> assertNull(malEscritos.hasta()),
                    () -> assertNull(malEscritos.tipo()),
                    () -> assertNull(nulos.desde()),
                    () -> assertNull(nulos.hasta()),
                    () -> assertNull(nulos.tipo()),
                    () -> assertNull(tipoEnBlanco.tipo()));
        }
    }

    @Nested
    @DisplayName("Traducción de errores del servidor")
    class Errores {

        @Test
        @DisplayName("Cada excepción se traduce a su tipo de error con el mismo mensaje")
        void traduceErrores() {
            // Preparar y ejecutar
            servicio.errorALanzar = new SecurityException("No es administrador");
            RespuestaActividad permisos = controlador.consultar("MED-1", null, null, null, null);
            servicio.errorALanzar = new IllegalArgumentException("Fechas");
            RespuestaActividad validacion = controlador.consultar("ADMIN-1", null, "2026-12-02", "2026-12-01", null);
            servicio.errorALanzar = new IllegalStateException("Otro problema");
            RespuestaActividad conflicto = controlador.consultar("ADMIN-1", null, null, null, null);
            // Comprobar
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.tipoError()),
                    () -> assertEquals("No es administrador", permisos.mensaje()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.tipoError()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.tipoError()),
                    () -> assertNull(conflicto.resultado()));
        }

        @Test
        @DisplayName("ERR: el controlador exige un servicio y la respuesta, un resultado o un tipo de error")
        void argumentosObligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new ActividadControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaActividad.correcta(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaActividad.error(null, "x")));
        }
    }
}

package es.uclm.esi.iso2.cliente.web.administrador.auditoria;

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

import es.uclm.esi.iso2.cliente.web.administrador.auditoria.RespuestaAuditoria.TipoError;
import es.uclm.esi.iso2.servidor.administrador.auditoria.DatosConsultaAuditoria;
import es.uclm.esi.iso2.servidor.administrador.auditoria.IAuditoriaAccesosService;
import es.uclm.esi.iso2.servidor.administrador.auditoria.ResultadoAuditoria;

/**
 * Tests del controlador del CU35 en el cliente web (sub-issue #146). Solo JUnit Jupiter: el servicio del
 * servidor se sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU35 cliente - Controlador de la auditoría")
class AuditoriaControladorTest {

    private static final ResultadoAuditoria VACIO = new ResultadoAuditoria("PAC-1", null, null, List.of());

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IAuditoriaAccesosService {
        String ultimoAdministrador;
        DatosConsultaAuditoria ultimosDatos;
        RuntimeException errorALanzar;

        @Override
        public ResultadoAuditoria consultarAccesos(String idAdministrador, DatosConsultaAuditoria datos) {
            ultimoAdministrador = idAdministrador;
            ultimosDatos = datos;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return VACIO;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final AuditoriaControlador controlador = new AuditoriaControlador(servicio);

    @Nested
    @DisplayName("Llamada al servidor")
    class Llamada {

        @Test
        @DisplayName("CE: pasa el administrador, el paciente y las fechas convertidas, y devuelve el resultado")
        void consultaCorrecta() {
            // Ejecutar
            RespuestaAuditoria respuesta = controlador.consultar("ADMIN-1", "PAC-1", " 2026-11-01 ", "2026-11-30");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(VACIO, respuesta.resultado()),
                    () -> assertEquals("ADMIN-1", servicio.ultimoAdministrador),
                    () -> assertEquals(new DatosConsultaAuditoria("PAC-1", LocalDate.of(2026, 11, 1),
                            LocalDate.of(2026, 11, 30)), servicio.ultimosDatos));
        }

        @Test
        @DisplayName("ERR: fechas vacías, nulas o mal escritas se envían como null (sin límite)")
        void fechasNoReconocidas() {
            // Ejecutar
            controlador.consultar("ADMIN-1", "PAC-1", "01/11/2026", " ");
            DatosConsultaAuditoria malEscritas = servicio.ultimosDatos;
            controlador.consultar("ADMIN-1", "PAC-1", null, "2026-13-40");
            DatosConsultaAuditoria nulas = servicio.ultimosDatos;
            // Comprobar
            assertAll(
                    () -> assertNull(malEscritas.desde()),
                    () -> assertNull(malEscritas.hasta()),
                    () -> assertNull(nulas.desde()),
                    () -> assertNull(nulas.hasta()));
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
            RespuestaAuditoria permisos = controlador.consultar("MED-1", "PAC-1", null, null);
            servicio.errorALanzar = new IllegalArgumentException("Falta el paciente");
            RespuestaAuditoria validacion = controlador.consultar("ADMIN-1", "", null, null);
            servicio.errorALanzar = new IllegalStateException("Otro problema");
            RespuestaAuditoria conflicto = controlador.consultar("ADMIN-1", "PAC-1", null, null);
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
                    () -> assertThrows(NullPointerException.class, () -> new AuditoriaControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaAuditoria.correcta(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaAuditoria.error(null, "x")));
        }
    }
}

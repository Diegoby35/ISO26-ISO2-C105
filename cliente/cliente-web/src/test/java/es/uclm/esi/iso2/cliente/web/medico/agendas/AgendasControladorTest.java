package es.uclm.esi.iso2.cliente.web.medico.agendas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.agendas.RespuestaAgenda.TipoError;
import es.uclm.esi.iso2.servidor.agenda.EstadoHueco;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.medico.agendas.DatosHueco;
import es.uclm.esi.iso2.servidor.medico.agendas.HuecoAgenda;
import es.uclm.esi.iso2.servidor.medico.agendas.IGestionAgendasService;
import es.uclm.esi.iso2.servidor.medico.agendas.ResultadoAgenda;

/**
 * Tests del controlador del CU16 en el cliente web (sub-issue #107). Solo JUnit Jupiter: el servicio
 * del servidor se sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU16 cliente - Controlador de agendas")
class AgendasControladorTest {

    private static final ResultadoAgenda AGENDA = new ResultadoAgenda("AG-1", "SALA-1", Modalidad.RADIOGRAFIA,
            "MED-1", LocalDate.of(2026, 11, 17),
            List.of(new HuecoAgenda(LocalTime.of(9, 0), LocalTime.of(9, 15), EstadoHueco.LIBRE, null)), true);

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IGestionAgendasService {
        String ultimoMedico;
        String ultimaAgenda;
        DatosHueco ultimosDatos;
        RuntimeException errorALanzar;

        private ResultadoAgenda responder(String idMedico, String idAgenda, DatosHueco datos) {
            ultimoMedico = idMedico;
            ultimaAgenda = idAgenda;
            ultimosDatos = datos;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return AGENDA;
        }

        @Override
        public ResultadoAgenda consultarAgenda(String idMedico, String idAgenda) {
            return responder(idMedico, idAgenda, null);
        }

        @Override
        public ResultadoAgenda bloquearHueco(String idMedico, DatosHueco datos) {
            return responder(idMedico, datos.idAgenda(), datos);
        }

        @Override
        public ResultadoAgenda desbloquearHueco(String idMedico, DatosHueco datos) {
            return responder(idMedico, datos.idAgenda(), datos);
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final AgendasControlador controlador = new AgendasControlador(servicio);

    @Nested
    @DisplayName("Llamadas correctas al servidor")
    class LlamadasCorrectas {

        @Test
        @DisplayName("Ver una agenda pasa el médico y la agenda al servidor y devuelve su resultado")
        void verAgenda() {
            // Ejecutar
            RespuestaAgenda respuesta = controlador.verAgenda("MED-1", "AG-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(AGENDA, respuesta.agenda()),
                    () -> assertEquals("MED-1", servicio.ultimoMedico),
                    () -> assertEquals("AG-1", servicio.ultimaAgenda));
        }

        @Test
        @DisplayName("Bloquear convierte la hora (quitando espacios) y envía el motivo tal cual")
        void bloquear() {
            // Ejecutar
            RespuestaAgenda respuesta = controlador.bloquear("MED-1", "AG-1", " 09:00 ", "Urgencias");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertEquals(new DatosHueco("AG-1", LocalTime.of(9, 0), "Urgencias"), servicio.ultimosDatos));
        }

        @Test
        @DisplayName("Desbloquear envía la hora convertida y ningún motivo")
        void desbloquear() {
            // Ejecutar
            RespuestaAgenda respuesta = controlador.desbloquear("MED-1", "AG-1", "09:15");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertEquals(new DatosHueco("AG-1", LocalTime.of(9, 15), null), servicio.ultimosDatos));
        }

        @Test
        @DisplayName("ERR: una hora vacía, nula o mal escrita se envía como null y la rechaza el servidor")
        void horaNoReconocida() {
            // Ejecutar y comprobar
            controlador.desbloquear("MED-1", "AG-1", "9h");
            assertNull(servicio.ultimosDatos.inicioHueco());
            controlador.bloquear("MED-1", "AG-1", null, "x");
            assertNull(servicio.ultimosDatos.inicioHueco());
            controlador.desbloquear("MED-1", "AG-1", " ");
            assertNull(servicio.ultimosDatos.inicioHueco());
        }
    }

    @Nested
    @DisplayName("Traducción de errores del servidor")
    class Errores {

        @Test
        @DisplayName("Cada excepción se traduce a su tipo de error con el mismo mensaje")
        void traduceErrores() {
            // Preparar y ejecutar
            servicio.errorALanzar = new SecurityException("Sin permiso");
            RespuestaAgenda permisos = controlador.bloquear("ADM-1", "AG-1", "09:00", "x");
            servicio.errorALanzar = new IllegalArgumentException("Dato incorrecto");
            RespuestaAgenda validacion = controlador.verAgenda("MED-1", "AG-99");
            servicio.errorALanzar = new IllegalStateException("Hueco ocupado");
            RespuestaAgenda conflicto = controlador.desbloquear("MED-1", "AG-1", "09:30");
            // Comprobar
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.tipoError()),
                    () -> assertEquals("Sin permiso", permisos.mensaje()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.tipoError()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.tipoError()),
                    () -> assertNull(conflicto.agenda()));
        }

        @Test
        @DisplayName("ERR: el controlador exige un servicio y la respuesta, una agenda o un tipo de error")
        void argumentosObligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new AgendasControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaAgenda.error(null, "x")),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaAgenda.correcta(null)));
        }
    }
}

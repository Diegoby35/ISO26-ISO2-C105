package es.uclm.esi.iso2.cliente.web.administracion.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.citas.RespuestaCitas.TipoError;
import es.uclm.esi.iso2.servidor.administracion.citas.DatosCrearCita;
import es.uclm.esi.iso2.servidor.administracion.citas.IGestionCitasAdminService;
import es.uclm.esi.iso2.servidor.administracion.citas.ResultadoCita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Tests del controlador del CU25 en el cliente web. Solo JUnit Jupiter: el servicio del servidor se
 * sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU25 cliente - Controlador de citas")
class CitasControladorTest {

    private static final ResultadoCita CITA = new ResultadoCita("CITA-1", "PAC-1", TipoCita.CONSULTA, "MED-1",
            null, LocalDateTime.of(2026, 11, 18, 9, 30), EstadoCita.PROGRAMADA, "Cita programada correctamente");

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IGestionCitasAdminService {
        String operacion;
        String ultimoUsuario;
        String ultimaCita;
        String ultimoPaciente;
        DatosCrearCita ultimosDatos;
        LocalDateTime ultimaFecha;
        RuntimeException errorALanzar;

        private ResultadoCita responder(String operacion, String idUsuario, String idCita) {
            this.operacion = operacion;
            this.ultimoUsuario = idUsuario;
            this.ultimaCita = idCita;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return CITA;
        }

        @Override
        public ResultadoCita programarCita(String idUsuarioAdmin, DatosCrearCita datos) {
            ultimosDatos = datos;
            return responder("programar", idUsuarioAdmin, null);
        }

        @Override
        public ResultadoCita reprogramarCita(String idUsuarioAdmin, String idCita, LocalDateTime nuevaFechaHora) {
            ultimaFecha = nuevaFechaHora;
            return responder("reprogramar", idUsuarioAdmin, idCita);
        }

        @Override
        public ResultadoCita marcarCitaRealizada(String idUsuarioAdmin, String idCita) {
            return responder("realizada", idUsuarioAdmin, idCita);
        }

        @Override
        public ResultadoCita cancelarCita(String idUsuarioAdmin, String idCita) {
            return responder("cancelar", idUsuarioAdmin, idCita);
        }

        @Override
        public ResultadoCita consultarCita(String idUsuarioAdmin, String idCita) {
            return responder("consultar", idUsuarioAdmin, idCita);
        }

        @Override
        public List<ResultadoCita> consultarHistorialPaciente(String idUsuarioAdmin, String idPaciente) {
            ultimoPaciente = idPaciente;
            return List.of(responder("historial", idUsuarioAdmin, null), CITA);
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final CitasControlador controlador = new CitasControlador(servicio);

    @Test
    @DisplayName("ERR: no se puede crear sin servicio")
    void sinServicio() {
        assertThrows(NullPointerException.class, () -> new CitasControlador(null));
    }

    @Nested
    @DisplayName("Programar una cita")
    class Programar {

        @Test
        @DisplayName("convierte el formulario en los datos del contrato y devuelve la cita creada")
        void convierteFormulario() {
            // Ejecutar
            RespuestaCitas respuesta = controlador.programar("ADMVO-1",
                    new FormularioCita(" PAC-1", "consulta", "MED-1", "  ", "2026-11-18T09:30"));
            // Comprobar
            DatosCrearCita datos = servicio.ultimosDatos;
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(CITA, respuesta.citas().get(0)),
                    () -> assertEquals("ADMVO-1", servicio.ultimoUsuario),
                    () -> assertEquals(" PAC-1", datos.getIdPaciente()),
                    () -> assertEquals(TipoCita.CONSULTA, datos.getTipoCita()),
                    () -> assertEquals("MED-1", datos.getIdDoctor()),
                    () -> assertNull(datos.getIdSalaOEquipo()),
                    () -> assertEquals(LocalDateTime.of(2026, 11, 18, 9, 30), datos.getFechaHora()));
        }

        @Test
        @DisplayName("CE no válidas: tipo y fecha desconocidos o vacíos se envían como null para que los rechace el servidor")
        void textosNoValidos() {
            // Ejecutar
            controlador.programar("ADMVO-1", new FormularioCita("PAC-1", "VISITA", null, "SALA-1", "mañana"));
            DatosCrearCita desconocidos = servicio.ultimosDatos;
            controlador.programar("ADMVO-1", new FormularioCita("PAC-1", " ", null, null, ""));
            DatosCrearCita vacios = servicio.ultimosDatos;
            // Comprobar
            assertAll(
                    () -> assertNull(desconocidos.getTipoCita()),
                    () -> assertNull(desconocidos.getFechaHora()),
                    () -> assertNull(desconocidos.getIdDoctor()),
                    () -> assertNull(vacios.getTipoCita()),
                    () -> assertNull(vacios.getFechaHora()));
        }

        @Test
        @DisplayName("ERR: sin formulario devuelve un error de datos sin llamar al servidor")
        void sinFormulario() {
            // Ejecutar
            RespuestaCitas respuesta = controlador.programar("ADMVO-1", null);
            // Comprobar
            assertAll(
                    () -> assertEquals(TipoError.VALIDACION, respuesta.tipoError()),
                    () -> assertNull(servicio.operacion));
        }
    }

    @Nested
    @DisplayName("Operaciones sobre una cita y consultas")
    class Operaciones {

        @Test
        @DisplayName("cada acción llama a su operación con el usuario y la cita")
        void llamaASuOperacion() {
            // Ejecutar y comprobar
            assertAll(
                    () -> {
                        controlador.reprogramar("ADMVO-1", "CITA-1", "2026-11-19T10:15");
                        assertEquals("reprogramar", servicio.operacion);
                        assertEquals(LocalDateTime.of(2026, 11, 19, 10, 15), servicio.ultimaFecha);
                    },
                    () -> {
                        controlador.marcarRealizada("ADMVO-1", "CITA-1");
                        assertEquals("realizada", servicio.operacion);
                    },
                    () -> {
                        controlador.cancelar("ADMVO-1", "CITA-1");
                        assertEquals("cancelar", servicio.operacion);
                    },
                    () -> {
                        controlador.consultar("ADMVO-1", "CITA-1");
                        assertEquals("consultar", servicio.operacion);
                        assertEquals("CITA-1", servicio.ultimaCita);
                    });
        }

        @Test
        @DisplayName("ERR: reprogramar con una fecha que no se entiende envía null")
        void reprogramarFechaNoValida() {
            // Ejecutar
            controlador.reprogramar("ADMVO-1", "CITA-1", "19/11/2026");
            // Comprobar
            assertNull(servicio.ultimaFecha);
        }

        @Test
        @DisplayName("el historial devuelve todas las citas del paciente")
        void historial() {
            // Ejecutar
            RespuestaCitas respuesta = controlador.historial("ADMVO-1", "PAC-1");
            // Comprobar
            assertAll(
                    () -> assertEquals(2, respuesta.citas().size()),
                    () -> assertEquals("PAC-1", servicio.ultimoPaciente));
        }
    }

    @Nested
    @DisplayName("Traducción de los errores del servidor")
    class Errores {

        @Test
        @DisplayName("SecurityException es un error de permisos")
        void permisos() {
            servicio.errorALanzar = new SecurityException("Acceso denegado");
            RespuestaCitas respuesta = controlador.consultar("MED-1", "CITA-1");
            assertAll(
                    () -> assertFalse(respuesta.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, respuesta.tipoError()),
                    () -> assertEquals("Acceso denegado", respuesta.mensaje()));
        }

        @Test
        @DisplayName("IllegalArgumentException es un error de datos")
        void validacion() {
            servicio.errorALanzar = new IllegalArgumentException("Cita no encontrada");
            assertEquals(TipoError.VALIDACION, controlador.cancelar("ADMVO-1", "X").tipoError());
        }

        @Test
        @DisplayName("IllegalStateException es un conflicto")
        void conflicto() {
            servicio.errorALanzar = new IllegalStateException("Ya realizada");
            assertEquals(TipoError.CONFLICTO, controlador.historial("ADMVO-1", "PAC-1").tipoError());
        }
    }
}

package es.uclm.esi.iso2.cliente.web.paciente.cambios;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.paciente.cambios.RespuestaCambiosCitas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.cambios.DatosSolicitudCambio;
import es.uclm.esi.iso2.servidor.paciente.cambios.EstadoSolicitudCambio;
import es.uclm.esi.iso2.servidor.paciente.cambios.FranjaHoraria;
import es.uclm.esi.iso2.servidor.paciente.cambios.ISolicitudCambioCitasService;
import es.uclm.esi.iso2.servidor.paciente.cambios.PreferenciaCambio;
import es.uclm.esi.iso2.servidor.paciente.cambios.ResultadoAgendaCambios;
import es.uclm.esi.iso2.servidor.paciente.cambios.ResultadoSolicitudCambio;

/** Tests del controlador del CU03 con un doble del servicio escrito a mano (sin Mockito). */
@DisplayName("CU03 cliente - Controlador de la solicitud de cambio de citas")
class CambiosCitasControladorTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 17, 17, 30);

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo indicado. */
    private static final class ServicioFalso implements ISolicitudCambioCitasService {
        String ultimoPaciente;
        DatosSolicitudCambio ultimosDatos;
        RuntimeException error;
        final ResultadoAgendaCambios agenda = new ResultadoAgendaCambios("PAC-3", List.of(), List.of());
        final ResultadoSolicitudCambio solicitud = new ResultadoSolicitudCambio("CAMB-1", "C-1", FECHA, "M",
                List.of(), FECHA.minusDays(5), EstadoSolicitudCambio.PENDIENTE, "Registrada");

        @Override
        public ResultadoAgendaCambios consultarAgenda(String idPaciente) {
            ultimoPaciente = idPaciente;
            if (error != null) {
                throw error;
            }
            return agenda;
        }

        @Override
        public ResultadoSolicitudCambio solicitarCambio(String idPaciente, DatosSolicitudCambio datos) {
            ultimoPaciente = idPaciente;
            ultimosDatos = datos;
            if (error != null) {
                throw error;
            }
            return solicitud;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final CambiosCitasControlador controlador = new CambiosCitasControlador(servicio);

    private static FormularioCambio formulario(String idCita, String motivo, String... fechasYFranjas) {
        String[] f = Arrays.copyOf(fechasYFranjas, 6);
        return new FormularioCambio(idCita, motivo, Arrays.asList(f[0], f[2], f[4]), Arrays.asList(f[1], f[3], f[5]));
    }

    @Nested
    @DisplayName("CA1 y CA2 - Pedir el cambio con las opciones preferidas")
    class Solicitar {

        @Test
        @DisplayName("CE: consulta la agenda del paciente sin espacios alrededor")
        void agenda() {
            // Ejecutar
            RespuestaCambiosCitas respuesta = controlador.consultarAgenda(" PAC-3 ");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(servicio.agenda, respuesta.agenda()),
                    () -> assertNull(respuesta.solicitud()),
                    () -> assertEquals("PAC-3", servicio.ultimoPaciente));
        }

        @Test
        @DisplayName("CE: convierte las filas rellenas en opciones, en orden, y omite las vacías")
        void convierteOpciones() {
            // Ejecutar
            RespuestaCambiosCitas respuesta = controlador.solicitarCambio("PAC-3",
                    formulario(" C-1 ", " Viaje ", "2026-12-20", "MANANA", "", " ", "2026-12-22", "INDIFERENTE"));
            // Comprobar
            assertAll(
                    () -> assertSame(servicio.solicitud, respuesta.solicitud()),
                    () -> assertNull(respuesta.agenda()),
                    () -> assertEquals("C-1", servicio.ultimosDatos.idCita()),
                    () -> assertEquals("Viaje", servicio.ultimosDatos.motivo()),
                    () -> assertEquals(List.of(new PreferenciaCambio(LocalDate.of(2026, 12, 20), FranjaHoraria.MANANA),
                            new PreferenciaCambio(LocalDate.of(2026, 12, 22), FranjaHoraria.INDIFERENTE)),
                            servicio.ultimosDatos.preferencias()));
        }

        @Test
        @DisplayName("ERR: un día o una franja que no entiende, o que falta, se envía como null para que decida el servidor")
        void textoNoValido() {
            // Ejecutar
            controlador.solicitarCambio(null, formulario(null, null, "20/12/2026", "MANANA", "2026-12-21", "NOCHE",
                    null, "TARDE"));
            // Comprobar
            assertAll(
                    () -> assertNull(servicio.ultimoPaciente),
                    () -> assertNull(servicio.ultimosDatos.idCita()),
                    () -> assertNull(servicio.ultimosDatos.motivo()),
                    () -> assertEquals(List.of(new PreferenciaCambio(null, FranjaHoraria.MANANA),
                            new PreferenciaCambio(LocalDate.of(2026, 12, 21), null),
                            new PreferenciaCambio(null, FranjaHoraria.TARDE)), servicio.ultimosDatos.preferencias()));
        }

        @Test
        @DisplayName("ERR: un día sin franja se envía con la franja a null")
        void diaSinFranja() {
            // Ejecutar
            controlador.solicitarCambio("PAC-3", formulario("C-1", "M", "2026-12-21", " "));
            // Comprobar
            assertEquals(List.of(new PreferenciaCambio(LocalDate.of(2026, 12, 21), null)),
                    servicio.ultimosDatos.preferencias());
        }

        @Test
        @DisplayName("CE: el formulario se lee de los campos de la petición y se completa a tres filas")
        void formularioDesdeCampos() {
            // Ejecutar
            FormularioCambio leido = FormularioCambio.desde(Map.of("idCita", "C-1", "motivo", "M",
                    "fecha1", "2026-12-20", "franja1", "TARDE"));
            FormularioCambio vacio = FormularioCambio.vacio("C-2");
            FormularioCambio nulo = new FormularioCambio("C-3", null, null, null);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("2026-12-20", "", ""), leido.fechas()),
                    () -> assertEquals(List.of("TARDE", "", ""), leido.franjas()),
                    () -> assertEquals("C-1", leido.idCita()),
                    () -> assertEquals(List.of("", "", ""), vacio.fechas()),
                    () -> assertEquals("", vacio.motivo()),
                    () -> assertEquals(List.of("", "", ""), nulo.franjas()));
        }
    }

    @Nested
    @DisplayName("Errores del servidor")
    class Errores {

        @Test
        @DisplayName("ERR: traduce permisos, validación y conflicto a su tipo de error con el mensaje")
        void traduceErrores() {
            // Preparar y ejecutar
            servicio.error = new SecurityException("Sin permiso");
            RespuestaCambiosCitas permisos = controlador.consultarAgenda("MED-1");
            servicio.error = new IllegalArgumentException("Falta el motivo");
            RespuestaCambiosCitas validacion = controlador.solicitarCambio("PAC-3", FormularioCambio.vacio("C-1"));
            servicio.error = new IllegalStateException("Ya pedida");
            RespuestaCambiosCitas conflicto = controlador.solicitarCambio("PAC-3", FormularioCambio.vacio("C-1"));
            // Comprobar
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.error()),
                    () -> assertEquals("Sin permiso", permisos.mensajeError()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.error()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.error()),
                    () -> assertEquals("Ya pedida", conflicto.mensajeError()));
        }

        @Test
        @DisplayName("ERR: un error sin mensaje se muestra vacío y el controlador exige el servicio")
        void obligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("", RespuestaCambiosCitas.error(TipoError.CONFLICTO, null).mensajeError()),
                    () -> assertThrows(NullPointerException.class, () -> new CambiosCitasControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaCambiosCitas.conAgenda(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaCambiosCitas.conSolicitud(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaCambiosCitas.error(null, "x")));
        }
    }
}

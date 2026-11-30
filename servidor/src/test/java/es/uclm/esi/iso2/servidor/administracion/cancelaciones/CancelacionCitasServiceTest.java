package es.uclm.esi.iso2.servidor.administracion.cancelaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionCita;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

@DisplayName("CU26 - Cancelación de una cita por el administrativo (Servidor)")
class CancelacionCitasServiceTest {

    private static final String ADMIN = "ADMVO-1";
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 30, 10, 0);

    private CitaRepositoryEnMemoria citas;
    private CancelacionRepositoryEnMemoria cancelaciones;
    private CancelacionCitasServiceImpl servicio;

    @BeforeEach
    void preparar() {
        citas = new CitaRepositoryEnMemoria();
        cancelaciones = new CancelacionRepositoryEnMemoria();
        servicio = new CancelacionCitasServiceImpl(citas, cancelaciones,
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN)), Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA));
        citas.guardar(cita("CITA-LEJANA", "PAC-2", AHORA.plusDays(5), EstadoCita.PROGRAMADA));
        citas.guardar(cita("CITA-PROXIMA", "PAC-2", AHORA.plusDays(1), EstadoCita.REPROGRAMADA));
        citas.guardar(cita("CITA-PASADA", "PAC-2", AHORA.minusDays(1), EstadoCita.PROGRAMADA));
        citas.guardar(cita("CITA-REALIZADA", "PAC-2", AHORA.minusDays(3), EstadoCita.REALIZADA));
        citas.guardar(cita("CITA-YA-CANCELADA", "PAC-2", AHORA.plusDays(2), EstadoCita.CANCELADA));
        citas.guardar(cita("CITA-OTRO", "PAC-1", AHORA.plusDays(1), EstadoCita.PROGRAMADA));
    }

    private static Cita cita(String id, String paciente, LocalDateTime fecha, EstadoCita estado) {
        return new Cita(id, paciente, TipoCita.CONSULTA, "MED-1", null, fecha, estado);
    }

    private ResultadoCancelacion cancelar(String idCita, String motivo) {
        return servicio.cancelarCita(ADMIN, new DatosCancelacion(idCita, motivo));
    }

    @Nested
    @DisplayName("CA1 - Solo el personal administrativo puede cancelar citas")
    class Permisos {

        @Test
        @DisplayName("ERR: un usuario que no es administrativo, vacío o nulo no consulta ni cancela, aunque los datos sean malos")
        void usuariosSinPermiso() {
            // Ejecutar y comprobar: el permiso se comprueba antes que los datos
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarCitasPaciente("MED-1", "PAC-2")),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarCitasPaciente(null, null)),
                    () -> assertThrows(SecurityException.class,
                            () -> servicio.cancelarCita(" ", new DatosCancelacion("CITA-LEJANA", "Motivo"))),
                    () -> assertThrows(SecurityException.class, () -> servicio.cancelarCita("PAC-2", null)));
            // Comprobar: no se ha tocado ninguna cita
            assertEquals(EstadoCita.PROGRAMADA, citas.buscarPorId("CITA-LEJANA").orElseThrow().getEstado());
        }

        @Test
        @DisplayName("CE: el identificador del administrativo se acepta con espacios alrededor")
        void administrativoConEspacios() {
            // Ejecutar
            ResultadoCancelacion resultado = servicio.cancelarCita(" ADMVO-1 ",
                    new DatosCancelacion("CITA-LEJANA", "Lo pide el paciente"));
            // Comprobar
            assertEquals(ADMIN, resultado.idUsuario());
        }
    }

    @Nested
    @DisplayName("CA2 - El administrativo ve las citas que puede cancelar y las ya canceladas")
    class Consulta {

        @Test
        @DisplayName("CE: solo salen las citas programadas o reprogramadas futuras del paciente, de la más próxima a la más lejana")
        void citasCancelables() {
            // Ejecutar
            ResultadoCitasPaciente resultado = servicio.consultarCitasPaciente(ADMIN, " PAC-2 ");
            // Comprobar
            assertAll(
                    () -> assertEquals("PAC-2", resultado.idPaciente()),
                    () -> assertEquals(List.of("CITA-PROXIMA", "CITA-LEJANA"),
                            resultado.cancelables().stream().map(ResultadoCitaCancelable::idCita).toList()),
                    () -> assertEquals(EstadoCita.REPROGRAMADA, resultado.cancelables().get(0).estado()),
                    () -> assertTrue(resultado.cancelaciones().isEmpty()));
        }

        @Test
        @DisplayName("CE: tras cancelar, la cita deja de salir como cancelable y aparece en el historial con su motivo")
        void historialDeCancelaciones() {
            // Preparar
            cancelar("CITA-PROXIMA", "Paciente ingresado");
            // Ejecutar
            ResultadoCitasPaciente resultado = servicio.consultarCitasPaciente(ADMIN, "PAC-2");
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("CITA-LEJANA"),
                            resultado.cancelables().stream().map(ResultadoCitaCancelable::idCita).toList()),
                    () -> assertEquals(1, resultado.cancelaciones().size()),
                    () -> assertEquals("Paciente ingresado", resultado.cancelaciones().get(0).motivo()),
                    () -> assertNull(resultado.cancelaciones().get(0).aviso()));
        }

        @Test
        @DisplayName("VL: un paciente sin citas devuelve las dos listas vacías")
        void pacienteSinCitas() {
            // Ejecutar
            ResultadoCitasPaciente resultado = servicio.consultarCitasPaciente(ADMIN, "PAC-9");
            // Comprobar
            assertAll(
                    () -> assertTrue(resultado.cancelables().isEmpty()),
                    () -> assertTrue(resultado.cancelaciones().isEmpty()));
        }

        @Test
        @DisplayName("ERR: el paciente es obligatorio")
        void pacienteObligatorio() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.consultarCitasPaciente(ADMIN, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.consultarCitasPaciente(ADMIN, "  ")));
        }
    }

    @Nested
    @DisplayName("CA3 - Cancelar una cita la marca CANCELADA sin borrarla, guarda el motivo y libera el hueco")
    class Cancelacion {

        @Test
        @DisplayName("CE: la cita pasa a CANCELADA, sigue en el sistema (D-12) y queda el registro con motivo, usuario y fechas")
        void cancelaCita() {
            // Ejecutar
            ResultadoCancelacion resultado = cancelar(" CITA-LEJANA ", "  El paciente no puede acudir  ");
            // Comprobar
            CancelacionCita guardada = cancelaciones.buscarPorCita("CITA-LEJANA").orElseThrow();
            assertAll(
                    () -> assertEquals(EstadoCita.CANCELADA, citas.buscarPorId("CITA-LEJANA").orElseThrow().getEstado()),
                    () -> assertEquals("CITA-LEJANA", resultado.idCita()),
                    () -> assertEquals("PAC-2", resultado.idPaciente()),
                    () -> assertEquals(AHORA.plusDays(5), resultado.fechaHoraCita()),
                    () -> assertEquals(AHORA, resultado.fechaHoraCancelacion()),
                    () -> assertEquals(OrigenCancelacion.ADMINISTRATIVO, resultado.origen()),
                    () -> assertEquals("El paciente no puede acudir", resultado.motivo()),
                    () -> assertTrue(resultado.idCancelacion().startsWith("CAN-")),
                    () -> assertTrue(resultado.aviso().contains("hueco queda libre")),
                    () -> assertEquals(resultado.idCancelacion(), guardada.id()));
        }

        @Test
        @DisplayName("CE: el hueco de la cita cancelada queda libre para el médico y para el paciente")
        void liberaHueco() {
            // Preparar
            assertTrue(citas.existeConflictoDoctor("MED-1", AHORA.plusDays(5), null));
            // Ejecutar
            cancelar("CITA-LEJANA", "Hueco necesario para una urgencia");
            // Comprobar
            assertAll(
                    () -> assertFalse(citas.existeConflictoDoctor("MED-1", AHORA.plusDays(5), null)),
                    () -> assertFalse(citas.existeConflictoPaciente("PAC-2", AHORA.plusDays(5), null)));
        }

        @Test
        @DisplayName("VL: se acepta un motivo de 500 caracteres justos")
        void motivoMaximo() {
            // Ejecutar
            ResultadoCancelacion resultado = cancelar("CITA-LEJANA", "x".repeat(CancelacionCitasServiceImpl.MAX_MOTIVO));
            // Comprobar
            assertEquals(CancelacionCitasServiceImpl.MAX_MOTIVO, resultado.motivo().length());
        }

        @Test
        @DisplayName("ERR: datos, cita y motivo son obligatorios, el motivo no pasa de 500 caracteres y la cita debe existir")
        void datosNoValidos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.cancelarCita(ADMIN, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> cancelar(null, "Motivo")),
                    () -> assertThrows(IllegalArgumentException.class, () -> cancelar(" ", "Motivo")),
                    () -> assertThrows(IllegalArgumentException.class, () -> cancelar("CITA-LEJANA", null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> cancelar("CITA-LEJANA", "   ")),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> cancelar("CITA-LEJANA", "x".repeat(CancelacionCitasServiceImpl.MAX_MOTIVO + 1))),
                    () -> assertThrows(IllegalArgumentException.class, () -> cancelar("CITA-NO-EXISTE", "Motivo")));
            // Comprobar: no se ha cancelado nada
            assertTrue(cancelaciones.obtenerTodas().isEmpty());
        }

        @Test
        @DisplayName("ERR: no se cancela una cita ya cancelada, realizada o que ya ha pasado")
        void estadosNoCancelables() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> cancelar("CITA-YA-CANCELADA", "Motivo")),
                    () -> assertThrows(IllegalStateException.class, () -> cancelar("CITA-REALIZADA", "Motivo")),
                    () -> assertThrows(IllegalStateException.class, () -> cancelar("CITA-PASADA", "Motivo")),
                    () -> assertEquals(EstadoCita.PROGRAMADA, citas.buscarPorId("CITA-PASADA").orElseThrow().getEstado()),
                    () -> assertTrue(cancelaciones.obtenerTodas().isEmpty()));
        }

        @Test
        @DisplayName("ERR: una cita cancelada no se puede cancelar dos veces")
        void dobleCancelacion() {
            // Preparar
            cancelar("CITA-LEJANA", "Primera vez");
            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class, () -> cancelar("CITA-LEJANA", "Segunda vez"));
            assertEquals(1, cancelaciones.obtenerTodas().size());
        }

        @Test
        @DisplayName("ERR: las dependencias del servicio son obligatorias")
        void dependenciasObligatorias() {
            // Preparar
            var control = new ControlAccesoAdministrativoEnMemoria(Set.of(ADMIN));
            Clock reloj = Clock.systemDefaultZone();
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new CancelacionCitasServiceImpl(null, cancelaciones, control, reloj)),
                    () -> assertThrows(NullPointerException.class, () -> new CancelacionCitasServiceImpl(citas, null, control, reloj)),
                    () -> assertThrows(NullPointerException.class, () -> new CancelacionCitasServiceImpl(citas, cancelaciones, null, reloj)),
                    () -> assertThrows(NullPointerException.class, () -> new CancelacionCitasServiceImpl(citas, cancelaciones, control, null)));
        }
    }
}

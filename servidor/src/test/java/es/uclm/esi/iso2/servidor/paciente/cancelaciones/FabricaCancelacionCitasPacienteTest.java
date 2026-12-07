package es.uclm.esi.iso2.servidor.paciente.cancelaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

@DisplayName("CU04 - Datos de ejemplo de la cancelación de citas por el paciente")
class FabricaCancelacionCitasPacienteTest {

    private static final String PACIENTE = FabricaCancelacionCitasPaciente.PACIENTE_EJEMPLO;

    private final ICancelacionCitasPacienteService servicio = FabricaCancelacionCitasPaciente.crearConDatosDeEjemplo(
            new CitaRepositoryEnMemoria(), new CancelacionRepositoryEnMemoria(),
            FabricaHistorialPruebas.registroPacientesDeEjemplo(),
            Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneId.of("Europe/Madrid")));

    @Test
    @DisplayName("CE: el paciente de ejemplo tiene dos citas pendientes y una cancelada por el administrativo")
    void agendaDeEjemplo() {
        // Ejecutar
        ResultadoAgendaPaciente agenda = servicio.consultarAgenda(PACIENTE);
        // Comprobar
        assertAll(
                () -> assertEquals(List.of(FabricaCancelacionCitasPaciente.CITA_CONSULTA,
                        FabricaCancelacionCitasPaciente.CITA_PRUEBA),
                        agenda.pendientes().stream().map(ResultadoCitaPaciente::idCita).toList()),
                () -> assertEquals(OrigenCancelacion.ADMINISTRATIVO, agenda.canceladas().get(0).origen()),
                () -> assertNull(agenda.canceladas().get(0).motivo()));
    }

    @Test
    @DisplayName("CE y ERR: cancela la consulta; la cita pasada y la de otro paciente dan sus errores")
    void accionesDeEjemplo() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(FabricaCancelacionCitasPaciente.CITA_CONSULTA, servicio.solicitarCancelacion(
                        PACIENTE, new DatosSolicitudCancelacion(FabricaCancelacionCitasPaciente.CITA_CONSULTA,
                                "Motivo")).idCita()),
                () -> assertThrows(IllegalStateException.class, () -> servicio.solicitarCancelacion(PACIENTE,
                        new DatosSolicitudCancelacion(FabricaCancelacionCitasPaciente.CITA_PASADA, "Motivo"))),
                () -> assertThrows(SecurityException.class, () -> servicio.solicitarCancelacion(PACIENTE,
                        new DatosSolicitudCancelacion(FabricaCancelacionCitasPaciente.CITA_DE_OTRO_PACIENTE, "M"))));
    }

    @Test
    @DisplayName("CE: la variante sin argumentos también monta el servicio con los datos de ejemplo")
    void varianteSinArgumentos() {
        // Ejecutar y comprobar
        assertTrue(FabricaCancelacionCitasPaciente.crearConDatosDeEjemplo().consultarAgenda(PACIENTE)
                .pendientes().size() >= 2);
    }
}

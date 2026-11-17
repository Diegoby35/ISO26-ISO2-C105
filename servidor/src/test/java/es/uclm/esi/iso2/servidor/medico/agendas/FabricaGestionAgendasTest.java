package es.uclm.esi.iso2.servidor.medico.agendas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.EstadoHueco;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;

/** Tests de la fábrica del CU16 con datos de ejemplo. */
@DisplayName("CU16 - Fábrica con datos de ejemplo")
class FabricaGestionAgendasTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 16).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("Monta un servicio con tres agendas futuras y un hueco ocupado")
    void datosDeEjemplo() {
        // Preparar
        AgendaRepositoryEnMemoria agendas = new AgendaRepositoryEnMemoria();
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        // Ejecutar
        IGestionAgendasService service = FabricaGestionAgendas.crearConDatosDeEjemplo(agendas, citas, RELOJ);
        ResultadoAgenda rx = service.consultarAgenda(FabricaGestionAgendas.MEDICO_EJEMPLO, "AG-RX-1");
        // Comprobar
        assertAll(
                () -> assertEquals(3, agendas.buscarNoRealizadas().size()),
                () -> assertEquals(1, citas.obtenerTodas().size()),
                () -> assertEquals(EstadoHueco.OCUPADO, rx.huecos().stream()
                        .filter(h -> h.inicio().equals(LocalTime.of(9, 30))).findFirst().orElseThrow().estado()),
                () -> assertTrue(rx.gestionable()),
                () -> assertFalse(service.consultarAgenda(FabricaGestionAgendas.MEDICO_EJEMPLO, "AG-RM-1").gestionable()),
                () -> assertThrows(SecurityException.class, () -> service.consultarAgenda("ADM-1", "AG-RX-1")));
    }

    @Test
    @DisplayName("La variante sin parámetros usa el reloj del sistema")
    void varianteSinParametros() {
        // Ejecutar
        IGestionAgendasService service = FabricaGestionAgendas.crearConDatosDeEjemplo();
        // Comprobar
        assertEquals("AG-TAC-1",
                service.consultarAgenda(FabricaGestionAgendas.OTRO_MEDICO_EJEMPLO, "AG-TAC-1").idAgenda());
    }
}

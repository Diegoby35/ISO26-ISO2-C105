package es.uclm.esi.iso2.servidor.medico.agendas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.EstadoHueco;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;

/** Tests de la fábrica del CU17 con los datos de ejemplo del CU16. */
@DisplayName("CU17 - Fábrica con datos de ejemplo")
class FabricaConsultaAgendasTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 16).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("Lista las tres agendas de ejemplo del CU16, con el hueco ocupado de la sala de radiografía")
    void datosDeEjemplo() {
        // Preparar
        AgendaRepositoryEnMemoria agendas = new AgendaRepositoryEnMemoria();
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        // Ejecutar
        IConsultaAgendasService service = FabricaConsultaAgendas.crearConDatosDeEjemplo(agendas, citas, RELOJ);
        ResultadoConsultaAgendas resultado =
                service.consultarAgendas(FabricaGestionAgendas.MEDICO_EJEMPLO, DatosConsultaAgendas.sinFiltros());
        ResultadoAgenda rx = resultado.agendas().stream()
                .filter(a -> a.idAgenda().equals("AG-RX-1")).findFirst().orElseThrow();
        // Comprobar
        assertAll(
                () -> assertEquals(List.of("AG-RX-1", "AG-RM-1", "AG-TAC-1"),
                        resultado.agendas().stream().map(ResultadoAgenda::idAgenda).toList()),
                () -> assertEquals(EstadoHueco.OCUPADO, rx.huecos().stream()
                        .filter(h -> h.inicio().equals(LocalTime.of(9, 30))).findFirst().orElseThrow().estado()),
                () -> assertThrows(SecurityException.class,
                        () -> service.consultarAgendas("ADM-1", DatosConsultaAgendas.sinFiltros())));
    }

    @Test
    @DisplayName("La variante sin parámetros usa el reloj del sistema y también tiene agendas")
    void varianteSinParametros() {
        // Ejecutar
        IConsultaAgendasService service = FabricaConsultaAgendas.crearConDatosDeEjemplo();
        // Comprobar
        assertFalse(service.consultarAgendas(FabricaGestionAgendas.OTRO_MEDICO_EJEMPLO,
                DatosConsultaAgendas.sinFiltros()).estaVacio());
    }
}

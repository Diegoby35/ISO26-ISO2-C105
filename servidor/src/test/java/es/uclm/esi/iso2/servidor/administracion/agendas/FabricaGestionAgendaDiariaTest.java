package es.uclm.esi.iso2.servidor.administracion.agendas;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CU27 - FabricaGestionAgendaDiaria")
class FabricaGestionAgendaDiariaTest {

    @Test
    @DisplayName("La fábrica inicializa el servicio con datos de ejemplo y administrativo autorizado")
    void crearConDatosDeEjemplo() {
        // Preparar y Ejecutar
        IGestionAgendaDiariaService servicio = FabricaGestionAgendaDiaria.crearConDatosDeEjemplo();

        // Comprobar que el administrativo de ejemplo puede consultar eventos precargados
        List<ResultadoEventoAgenda> eventos = servicio.consultarAgendaDiaria(
                FabricaGestionAgendaDiaria.ADMINISTRATIVO_EJEMPLO,
                FabricaGestionAgendaDiaria.MEDICO_EJEMPLO,
                LocalDate.now()
        );

        assertNotNull(eventos);
        assertFalse(eventos.isEmpty());
        assertTrue(eventos.stream().anyMatch(e -> e.id().equals(FabricaGestionAgendaDiaria.EVENTO_EJEMPLO_ID)));
    }
}

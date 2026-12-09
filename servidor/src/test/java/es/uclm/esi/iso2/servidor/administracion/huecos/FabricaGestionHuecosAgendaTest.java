package es.uclm.esi.iso2.servidor.administracion.huecos;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CU30 - FabricaGestionHuecosAgenda")
class FabricaGestionHuecosAgendaTest {

    @Test
    @DisplayName("Crea el servicio con agendas y huecos liberados por cancelación de ejemplo")
    void creaServicioConDatosDeEjemplo() {
        // Preparar & Ejecutar
        IGestionHuecosAgendaService servicio = FabricaGestionHuecosAgenda.crearConDatosDeEjemplo();
        ResultadoHuecosAgenda res = servicio.consultarHuecosDisponibles(
                FabricaGestionHuecosAgenda.ADMINISTRATIVO_EJEMPLO, null);

        // Comprobar
        assertAll(
                () -> assertFalse(res.huecos().isEmpty()),
                () -> assertTrue(res.huecos().stream().anyMatch(HuecoDisponible::liberadoPorCancelacion)),
                () -> assertFalse(res.entradasCompatibles().isEmpty()));
    }

    @Test
    @DisplayName("ResultadoHuecosAgenda normaliza listas nulas a listas vacías")
    void resultadoHuecosNormalizaNulos() {
        // Ejecutar
        ResultadoHuecosAgenda vacio = new ResultadoHuecosAgenda(null, null);

        // Comprobar
        assertAll(
                () -> assertTrue(vacio.huecos().isEmpty()),
                () -> assertTrue(vacio.entradasCompatibles().isEmpty()));
    }
}

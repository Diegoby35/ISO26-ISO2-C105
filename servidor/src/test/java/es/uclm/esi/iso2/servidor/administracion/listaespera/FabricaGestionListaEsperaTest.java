package es.uclm.esi.iso2.servidor.administracion.listaespera;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CU28 - FabricaGestionListaEspera")
class FabricaGestionListaEsperaTest {

    @Test
    @DisplayName("La fábrica monta el servicio con entradas de ejemplo y administrativo autorizado")
    void crearConDatosDeEjemplo() {
        // Preparar y Ejecutar
        IGestionListaEsperaService servicio = FabricaGestionListaEspera.crearConDatosDeEjemplo();
        ResultadoListaEspera lista = servicio.consultarListaEspera(FabricaGestionListaEspera.ADMINISTRATIVO_EJEMPLO, null);

        // Comprobar: ENTRADA_EJEMPLO_2 (URGENTE) debe ir antes que ENTRADA_EJEMPLO_1 (PREFERENTE)
        assertAll(
                () -> assertEquals(2, lista.entradas().size()),
                () -> assertEquals(FabricaGestionListaEspera.ENTRADA_EJEMPLO_2, lista.entradas().get(0).idEntrada()),
                () -> assertEquals(FabricaGestionListaEspera.ENTRADA_EJEMPLO_1, lista.entradas().get(1).idEntrada()));
    }
}

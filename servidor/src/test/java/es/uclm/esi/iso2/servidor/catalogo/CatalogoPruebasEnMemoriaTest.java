package es.uclm.esi.iso2.servidor.catalogo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Catálogo de tipos de prueba en memoria")
class CatalogoPruebasEnMemoriaTest {

    private static final TipoPrueba RX = new TipoPrueba("RX", "Radiografía", Modalidad.RADIOGRAFIA,
            RequisitosPrueba.ninguno());
    private static final TipoPrueba ECO = new TipoPrueba("ECO", "Ecografía", Modalidad.ECOGRAFIA,
            RequisitosPrueba.ninguno());

    @Test
    @DisplayName("encuentra un tipo por su código")
    void buscaPorCodigo() {
        ICatalogoPruebas catalogo = new CatalogoPruebasEnMemoria(List.of(RX, ECO));

        assertEquals(ECO, catalogo.buscarPorCodigo("ECO").orElseThrow());
    }

    @Test
    @DisplayName("devuelve vacío para un código desconocido o nulo")
    void codigoDesconocido() {
        ICatalogoPruebas catalogo = new CatalogoPruebasEnMemoria(List.of(RX));

        assertTrue(catalogo.buscarPorCodigo("NO-EXISTE").isEmpty());
        assertTrue(catalogo.buscarPorCodigo(null).isEmpty());
    }

    @Test
    @DisplayName("lista los tipos en el orden en que se dieron, sin permitir modificarlos desde fuera")
    void listaOrdenadaEInmutable() {
        ICatalogoPruebas catalogo = new CatalogoPruebasEnMemoria(List.of(RX, ECO));

        assertEquals(List.of(RX, ECO), catalogo.listarTipos());
        assertThrows(UnsupportedOperationException.class, () -> catalogo.listarTipos().clear());
    }

    @Test
    @DisplayName("rechaza tipos nulos")
    void rechazaNulos() {
        assertThrows(NullPointerException.class, () -> new CatalogoPruebasEnMemoria(Arrays.asList(RX, null)));
    }

    @Test
    @DisplayName("los datos de ejemplo cubren todas las modalidades del enunciado")
    void datosDeEjemploCubrenModalidades() {
        Set<Modalidad> modalidades = CatalogoPruebasEnMemoria.conDatosDeEjemplo().listarTipos().stream()
                .map(TipoPrueba::modalidad)
                .collect(Collectors.toSet());

        assertEquals(Set.of(Modalidad.values()), modalidades);
    }
}

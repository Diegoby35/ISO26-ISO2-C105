package es.uclm.esi.iso2.servidor.catalogo;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests de la edición del catálogo de tipos de prueba que usa el CU32 (D-25). */
@DisplayName("CU32 - Catálogo de tipos de prueba editable")
class CatalogoPruebasEditableTest {

    private static TipoPrueba tipo(String codigo, String nombre) {
        return new TipoPrueba(codigo, nombre, Modalidad.TAC, RequisitosPrueba.ninguno());
    }

    @Test
    @DisplayName("CE: guardar un código nuevo lo añade al final y devuelve true")
    void altaDeUnTipo() {
        // Preparar
        CatalogoPruebasEnMemoria catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
        // Ejecutar
        boolean nuevo = catalogo.guardar(tipo("TAC-CRANEO", "TAC craneal"));
        // Comprobar
        List<TipoPrueba> tipos = catalogo.listarTipos();
        assertAll(
                () -> assertTrue(nuevo),
                () -> assertEquals(6, tipos.size()),
                () -> assertEquals("TAC-CRANEO", tipos.get(5).codigo()));
    }

    @Test
    @DisplayName("CE: guardar un código existente lo sustituye en su sitio y devuelve false")
    void modificacionDeUnTipo() {
        // Preparar
        CatalogoPruebasEnMemoria catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
        // Ejecutar
        boolean nuevo = catalogo.guardar(tipo("RX-TORAX", "Radiografía de tórax PA y lateral"));
        // Comprobar
        assertAll(
                () -> assertFalse(nuevo),
                () -> assertEquals(5, catalogo.listarTipos().size()),
                () -> assertEquals("Radiografía de tórax PA y lateral", catalogo.listarTipos().get(0).nombre()));
    }

    @Test
    @DisplayName("ERR: no admite un tipo nulo")
    void tipoNulo() {
        // Ejecutar y comprobar
        assertThrows(NullPointerException.class, () -> CatalogoPruebasEnMemoria.conDatosDeEjemplo().guardar(null));
    }

    @Test
    @DisplayName("CE: varias altas a la vez mientras se lee el catálogo no pierden ningún tipo")
    void altasSimultaneas() throws InterruptedException {
        // Preparar
        CatalogoPruebasEnMemoria catalogo = new CatalogoPruebasEnMemoria(List.of());
        ExecutorService hilos = Executors.newFixedThreadPool(8);
        // Ejecutar
        IntStream.range(0, 200).forEach(i -> hilos.submit(() -> {
            catalogo.guardar(tipo("T-" + i, "Prueba " + i));
            catalogo.listarTipos();
        }));
        hilos.shutdown();
        // Comprobar
        assertAll(
                () -> assertTrue(hilos.awaitTermination(10, TimeUnit.SECONDS)),
                () -> assertEquals(200, catalogo.listarTipos().size()));
    }
}

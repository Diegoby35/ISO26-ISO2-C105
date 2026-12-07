package es.uclm.esi.iso2.servidor.integracion.pacs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/** Tests del RIS/PACS simulado y de sus datos (CU19, D-40). */
@DisplayName("CU19 - RIS/PACS simulado")
class RisPacsSimuladoTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 7, 9, 0);

    private static EstudioImagen estudio(String idCita, int... imagenesPorSerie) {
        List<SerieImagen> series = new ArrayList<>();
        for (int i = 0; i < imagenesPorSerie.length; i++) {
            series.add(new SerieImagen("1.2." + idCita + "." + (i + 1), i + 1, "Serie " + (i + 1), imagenesPorSerie[i]));
        }
        return new EstudioImagen("1.2." + idCita, idCita, "PAC-1", Modalidad.TAC, FECHA, "Estudio", series);
    }

    @Test
    @DisplayName("Devuelve el estudio registrado de una prueba, también con espacios en la cita")
    void buscaPorCita() {
        RisPacsSimulado pacs = new RisPacsSimulado();
        EstudioImagen estudio = estudio("C1", 2, 3);
        pacs.registrarEstudio(estudio);
        assertEquals(estudio, pacs.buscarEstudioDePrueba("C1").orElseThrow());
        assertEquals(estudio, pacs.buscarEstudioDePrueba(" C1 ").orElseThrow());
        assertEquals(5, estudio.numeroImagenes());
    }

    @Test
    @DisplayName("Sin estudio, o con la cita nula, devuelve vacío")
    void sinEstudio() {
        RisPacsSimulado pacs = new RisPacsSimulado();
        assertTrue(pacs.buscarEstudioDePrueba("C1").isEmpty());
        assertTrue(pacs.buscarEstudioDePrueba(null).isEmpty());
    }

    @Test
    @DisplayName("Registrar otra vez el estudio de una prueba lo sustituye")
    void sustituye() {
        RisPacsSimulado pacs = new RisPacsSimulado();
        pacs.registrarEstudio(estudio("C1", 1));
        pacs.registrarEstudio(estudio("C1", 4));
        assertEquals(4, pacs.buscarEstudioDePrueba("C1").orElseThrow().numeroImagenes());
    }

    @Test
    @DisplayName("Si no está disponible, lanza PacsNoDisponibleException hasta que vuelve")
    void noDisponible() {
        RisPacsSimulado pacs = new RisPacsSimulado();
        pacs.registrarEstudio(estudio("C1", 1));
        pacs.setDisponible(false);
        PacsNoDisponibleException error = assertThrows(PacsNoDisponibleException.class,
                () -> pacs.buscarEstudioDePrueba("C1"));
        assertEquals(RisPacsSimulado.MENSAJE_NO_DISPONIBLE, error.getMessage());
        pacs.setDisponible(true);
        assertTrue(pacs.buscarEstudioDePrueba("C1").isPresent());
    }

    @Test
    @DisplayName("No se puede registrar un estudio nulo")
    void estudioNulo() {
        NullPointerException error = assertThrows(NullPointerException.class,
                () -> new RisPacsSimulado().registrarEstudio(null));
        assertEquals("El estudio no puede ser nulo", error.getMessage());
    }

    @ParameterizedTest(name = "número de serie {0}")
    @ValueSource(ints = {0, -1})
    @DisplayName("Valor límite: las series se numeran desde 1")
    void numeroDeSerie(int numero) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new SerieImagen("1.2", numero, "PA", 1));
        assertEquals("El número de la serie empieza en 1", error.getMessage());
    }

    @Test
    @DisplayName("Valor límite: una serie puede tener 0 imágenes, pero no -1")
    void numeroDeImagenes() {
        assertEquals(0, new SerieImagen("1.2", 1, "PA", 0).numeroImagenes());
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new SerieImagen("1.2", 1, "PA", -1));
        assertEquals("El número de imágenes no puede ser negativo", error.getMessage());
    }

    @Test
    @DisplayName("Las series del estudio no se pueden cambiar desde fuera")
    void seriesInmutables() {
        List<SerieImagen> series = new ArrayList<>(List.of(new SerieImagen("1.2.1", 1, "PA", 1)));
        EstudioImagen estudio = new EstudioImagen("1.2", "C1", "PAC-1", Modalidad.TAC, FECHA, null, series);
        series.clear();
        assertEquals(1, estudio.series().size());
        assertThrows(UnsupportedOperationException.class, () -> estudio.series().clear());
    }
}

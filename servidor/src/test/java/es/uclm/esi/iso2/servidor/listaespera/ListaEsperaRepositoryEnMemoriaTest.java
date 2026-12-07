package es.uclm.esi.iso2.servidor.listaespera;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

@DisplayName("CU28 - Modelo y repositorio de lista de espera")
class ListaEsperaRepositoryEnMemoriaTest {

    private ListaEsperaRepositoryEnMemoria repo;
    private final LocalDateTime base = LocalDateTime.of(2026, 11, 29, 10, 0);

    @BeforeEach
    void setUp() {
        repo = new ListaEsperaRepositoryEnMemoria();
    }

    @Nested
    @DisplayName("Entidad EntradaListaEspera")
    class EntidadTest {

        @Test
        @DisplayName("Crea entrada válida, normaliza textos opcionales y permite retirada única")
        void crearYRetirar() {
            // Preparar & Ejecutar
            EntradaListaEspera entrada = new EntradaListaEspera(
                    "LE-1", "PAC-1", "SOL-1", "RX-TORAX",
                    Prioridad.URGENTE, null, base, EstadoEntradaListaEspera.ACTIVA);
            EntradaListaEspera conObs = new EntradaListaEspera(
                    "LE-2", "PAC-1", "SOL-2", "RX-TORAX",
                    Prioridad.ORDINARIA, "  Con espacios  ", base, EstadoEntradaListaEspera.ACTIVA);

            // Comprobar
            assertAll(
                    () -> assertTrue(entrada.estaActiva()),
                    () -> assertEquals("", entrada.observaciones()),
                    () -> assertEquals("Con espacios", conObs.observaciones()));

            EntradaListaEspera retirada = entrada.retirar();
            assertAll(
                    () -> assertFalse(retirada.estaActiva()),
                    () -> assertEquals(EstadoEntradaListaEspera.RETIRADA, retirada.estado()),
                    () -> assertThrows(IllegalStateException.class, retirada::retirar),
                    () -> assertThrows(IllegalStateException.class, () -> retirada.conPrioridad(Prioridad.URGENTE, "Motivo")));

            EntradaListaEspera priorizada = entrada.conPrioridad(Prioridad.PREFERENTE, "Empeoramiento");
            assertAll(
                    () -> assertEquals(Prioridad.PREFERENTE, priorizada.prioridad()),
                    () -> assertEquals("Empeoramiento", priorizada.observaciones()),
                    () -> assertEquals(base, priorizada.fechaInclusion()),
                    () -> assertThrows(IllegalStateException.class, () -> priorizada.conPrioridad(Prioridad.PREFERENTE, "Misma")),
                    () -> assertThrows(NullPointerException.class, () -> priorizada.conPrioridad(null, "Nula")));
        }

        @Test
        @DisplayName("ERR: rechaza campos obligatorios nulos o en blanco")
        void rechazaCamposInvalidos() {
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> new EntradaListaEspera(
                            null, "PAC-1", "SOL-1", "RX", Prioridad.ORDINARIA, "", base, EstadoEntradaListaEspera.ACTIVA)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new EntradaListaEspera(
                            " ", "PAC-1", "SOL-1", "RX", Prioridad.ORDINARIA, "", base, EstadoEntradaListaEspera.ACTIVA)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new EntradaListaEspera(
                            "LE-1", null, "SOL-1", "RX", Prioridad.ORDINARIA, "", base, EstadoEntradaListaEspera.ACTIVA)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new EntradaListaEspera(
                            "LE-1", "  ", "SOL-1", "RX", Prioridad.ORDINARIA, "", base, EstadoEntradaListaEspera.ACTIVA)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new EntradaListaEspera(
                            "LE-1", "PAC-1", null, "RX", Prioridad.ORDINARIA, "", base, EstadoEntradaListaEspera.ACTIVA)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new EntradaListaEspera(
                            "LE-1", "PAC-1", " ", "RX", Prioridad.ORDINARIA, "", base, EstadoEntradaListaEspera.ACTIVA)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new EntradaListaEspera(
                            "LE-1", "PAC-1", "SOL-1", null, Prioridad.ORDINARIA, "", base, EstadoEntradaListaEspera.ACTIVA)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new EntradaListaEspera(
                            "LE-1", "PAC-1", "SOL-1", "  ", Prioridad.ORDINARIA, "", base, EstadoEntradaListaEspera.ACTIVA)),
                    () -> assertThrows(NullPointerException.class, () -> new EntradaListaEspera(
                            "LE-1", "PAC-1", "SOL-1", "RX", null, "", base, EstadoEntradaListaEspera.ACTIVA)),
                    () -> assertThrows(NullPointerException.class, () -> new EntradaListaEspera(
                            "LE-1", "PAC-1", "SOL-1", "RX", Prioridad.ORDINARIA, "", null, EstadoEntradaListaEspera.ACTIVA)),
                    () -> assertThrows(NullPointerException.class, () -> new EntradaListaEspera(
                            "LE-1", "PAC-1", "SOL-1", "RX", Prioridad.ORDINARIA, "", base, null)));
        }
    }

    @Nested
    @DisplayName("Repositorio en memoria")
    class RepositorioTest {

        @Test
        @DisplayName("Ordena activas por prioridad (URGENTE > PREFERENTE > ORDINARIA) y llegada")
        void ordenaActivas() {
            // Preparar
            EntradaListaEspera ordAntigua = new EntradaListaEspera("LE-1", "PAC-1", "S1", "RX", Prioridad.ORDINARIA, "", base.minusDays(2), EstadoEntradaListaEspera.ACTIVA);
            EntradaListaEspera pref = new EntradaListaEspera("LE-2", "PAC-1", "S2", "RX", Prioridad.PREFERENTE, "", base.minusHours(1), EstadoEntradaListaEspera.ACTIVA);
            EntradaListaEspera urgNueva = new EntradaListaEspera("LE-3", "PAC-2", "S3", "TAC", Prioridad.URGENTE, "", base, EstadoEntradaListaEspera.ACTIVA);
            EntradaListaEspera urgAntigua = new EntradaListaEspera("LE-4", "PAC-3", "S4", "ECO", Prioridad.URGENTE, "", base.minusHours(3), EstadoEntradaListaEspera.ACTIVA);
            EntradaListaEspera retirada = new EntradaListaEspera("LE-5", "PAC-3", "S5", "ECO", Prioridad.URGENTE, "", base.minusDays(5), EstadoEntradaListaEspera.RETIRADA);

            repo.guardar(ordAntigua);
            repo.guardar(pref);
            repo.guardar(urgNueva);
            repo.guardar(urgAntigua);
            repo.guardar(retirada);

            // Ejecutar
            List<EntradaListaEspera> activas = repo.buscarActivas();

            // Comprobar
            assertEquals(List.of("LE-4", "LE-3", "LE-2", "LE-1"),
                    activas.stream().map(EntradaListaEspera::idEntrada).toList());
            assertEquals(5, repo.obtenerTodas().size());
        }

        @Test
        @DisplayName("Búsquedas por id y solicitud activa manejan nulos, blancos y entradas retiradas")
        void busquedas() {
            // Preparar
            EntradaListaEspera e = new EntradaListaEspera("LE-1", "PAC-1", "SOL-1", "RX", Prioridad.ORDINARIA, "", base, EstadoEntradaListaEspera.ACTIVA);
            EntradaListaEspera retirada = new EntradaListaEspera("LE-2", "PAC-1", "SOL-RET", "RX", Prioridad.ORDINARIA, "", base, EstadoEntradaListaEspera.RETIRADA);
            repo.guardar(e);
            repo.guardar(retirada);

            // Comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> repo.guardar(null)),
                    () -> assertTrue(repo.buscarPorId("LE-1").isPresent()),
                    () -> assertTrue(repo.buscarPorId(null).isEmpty()),
                    () -> assertTrue(repo.buscarPorId("  ").isEmpty()),
                    () -> assertTrue(repo.buscarActivaPorSolicitud("sol-1").isPresent()),
                    () -> assertTrue(repo.buscarActivaPorSolicitud("SOL-RET").isEmpty()),
                    () -> assertTrue(repo.buscarActivaPorSolicitud(null).isEmpty()),
                    () -> assertTrue(repo.buscarActivaPorSolicitud(" ").isEmpty()),
                    () -> assertTrue(repo.buscarActivaPorSolicitud("OTRA").isEmpty()));
        }
    }
}

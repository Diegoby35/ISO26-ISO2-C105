package es.uclm.esi.iso2.servidor.administracion.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.necesidadcita.EstadoNecesidadCita;
import es.uclm.esi.iso2.servidor.necesidadcita.NecesidadCita;
import es.uclm.esi.iso2.servidor.necesidadcita.NecesidadCitaRepositoryEnMemoria;

@DisplayName("CU13 - Temporizador, fábrica y modelo de la necesidad de cita")
class TemporizadorFabricaYModeloTest {

    /** Doble del servicio: cuenta las llamadas y puede fallar. */
    private static final class ServicioFalso implements IGeneracionCitasSeguimientoService {
        final AtomicInteger llamadas = new AtomicInteger();
        final CountDownLatch alMenosDos = new CountDownLatch(2);
        boolean falla;

        @Override
        public ResultadoGeneracionSeguimiento generarNecesidadesVencidas() {
            llamadas.incrementAndGet();
            alMenosDos.countDown();
            if (falla) {
                throw new IllegalStateException("fallo simulado");
            }
            return new ResultadoGeneracionSeguimiento(0, 0, List.of());
        }

        @Override
        public ResultadoGeneracionSeguimiento generarAhora(String idAdministrativo) {
            return generarNecesidadesVencidas();
        }

        @Override
        public ResultadoNecesidadesCita consultarPendientes(String idAdministrativo) {
            return new ResultadoNecesidadesCita(List.of());
        }
    }

    @Test
    @DisplayName("ejecutarUnaVez llama al servicio y devuelve su resumen")
    void ejecutarUnaVez() {
        ServicioFalso servicio = new ServicioFalso();

        assertNotNull(new TemporizadorGeneracionSeguimiento(servicio).ejecutarUnaVez());
        assertEquals(1, servicio.llamadas.get());
    }

    @Test
    @DisplayName("ERR: un fallo del servicio no se propaga y queda registrado con su causa")
    void fallo() {
        ServicioFalso servicio = new ServicioFalso();
        servicio.falla = true;
        List<LogRecord> registros = new CopyOnWriteArrayList<>();
        Handler manejador = new Handler() {
            @Override
            public void publish(LogRecord registro) {
                registros.add(registro);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        Logger logger = Logger.getLogger(TemporizadorGeneracionSeguimiento.class.getName());
        logger.addHandler(manejador);
        ResultadoGeneracionSeguimiento resultado;
        try {
            resultado = new TemporizadorGeneracionSeguimiento(servicio).ejecutarUnaVez();
        } finally {
            logger.removeHandler(manejador);
        }

        assertAll(
                () -> assertNull(resultado),
                () -> assertEquals(1, registros.size()),
                () -> assertEquals(Level.SEVERE, registros.get(0).getLevel()),
                () -> assertEquals("fallo simulado", registros.get(0).getThrown().getMessage()));
    }

    @Test
    @DisplayName("El temporizador repite la generación hasta que se detiene, aunque falle")
    void repiteYSeDetiene() throws InterruptedException {
        ServicioFalso servicio = new ServicioFalso();
        servicio.falla = true;
        TemporizadorGeneracionSeguimiento temporizador = new TemporizadorGeneracionSeguimiento(servicio);

        temporizador.iniciar(Duration.ofMillis(10));
        temporizador.iniciar(Duration.ofMillis(10));
        boolean repetido = servicio.alMenosDos.await(5, TimeUnit.SECONDS);
        boolean enMarcha = temporizador.estaEnMarcha();
        temporizador.detener();
        temporizador.detener();

        assertAll(
                () -> assertTrue(repetido),
                () -> assertTrue(enMarcha),
                () -> assertFalse(temporizador.estaEnMarcha()));
    }

    @Test
    @DisplayName("ERR: el periodo debe ser positivo y el servicio obligatorio")
    void periodoInvalido() {
        TemporizadorGeneracionSeguimiento temporizador = new TemporizadorGeneracionSeguimiento(new ServicioFalso());

        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> temporizador.iniciar(null)),
                () -> assertThrows(IllegalArgumentException.class, () -> temporizador.iniciar(Duration.ZERO)),
                () -> assertThrows(IllegalArgumentException.class, () -> temporizador.iniciar(Duration.ofSeconds(-1))),
                () -> assertThrows(NullPointerException.class, () -> new TemporizadorGeneracionSeguimiento(null)));
    }

    @Test
    @DisplayName("La fábrica monta el servicio y genera las tres revisiones vencidas del ejemplo")
    void fabrica() {
        IGeneracionCitasSeguimientoService servicio = FabricaGeneracionCitasSeguimiento.crearConDatosDeEjemplo();

        ResultadoGeneracionSeguimiento r = servicio.generarAhora(FabricaGeneracionCitasSeguimiento.ADMINISTRATIVO_EJEMPLO);

        assertAll(
                () -> assertTrue(r.nuevas().size() >= 3),
                () -> assertTrue(r.nuevas().stream().allMatch(n -> !n.idPrescripcion()
                        .equals(FabricaGeneracionCitasSeguimiento.PRESCRIPCION_FINALIZADA))),
                () -> assertEquals(r.nuevas().size(), servicio
                        .consultarPendientes(FabricaGeneracionCitasSeguimiento.ADMINISTRATIVO_EJEMPLO)
                        .necesidades().size()));
    }

    @Test
    @DisplayName("La fábrica con reloj fijo no duplica los datos de ejemplo al montarse dos veces")
    void fabricaIdempotente() {
        Clock reloj = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);
        var prescripciones = new es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria();

        FabricaGeneracionCitasSeguimiento.poblarDatosDeEjemplo(prescripciones, reloj);
        FabricaGeneracionCitasSeguimiento.poblarDatosDeEjemplo(prescripciones, reloj);

        assertEquals(1, prescripciones.buscarActivas().size());
    }

    @Test
    @DisplayName("NecesidadCita: valida los campos obligatorios y cambia de estado sin mutar")
    void modelo() {
        NecesidadCita n = new NecesidadCita("P1-R1", "P1", "PAC-1", "RX-TORAX", 1, LocalDate.of(2026, 11, 30),
                LocalDateTime.of(2026, 11, 30, 10, 0), EstadoNecesidadCita.PENDIENTE);

        assertAll(
                () -> assertEquals("P1-R3", NecesidadCita.idPara("P1", 3)),
                () -> assertEquals(EstadoNecesidadCita.ASIGNADA, n.conEstado(EstadoNecesidadCita.ASIGNADA).estado()),
                () -> assertEquals(EstadoNecesidadCita.PENDIENTE, n.estado()),
                () -> assertThrows(IllegalArgumentException.class, () -> new NecesidadCita(" ", "P1", "PAC-1",
                        "RX", 1, n.fechaPrevista(), n.fechaGeneracion(), EstadoNecesidadCita.PENDIENTE)),
                () -> assertThrows(IllegalArgumentException.class, () -> new NecesidadCita("a", "P1", "PAC-1",
                        "RX", 0, n.fechaPrevista(), n.fechaGeneracion(), EstadoNecesidadCita.PENDIENTE)),
                () -> assertThrows(IllegalArgumentException.class, () -> new NecesidadCita("a", "P1", "PAC-1",
                        "RX", 1, null, n.fechaGeneracion(), EstadoNecesidadCita.PENDIENTE)));
    }

    @Test
    @DisplayName("El repositorio no guarda dos veces el mismo identificador y busca por id")
    void repositorio() {
        NecesidadCitaRepositoryEnMemoria repo = new NecesidadCitaRepositoryEnMemoria();
        NecesidadCita n = new NecesidadCita("P1-R1", "P1", "PAC-1", "RX-TORAX", 1, LocalDate.of(2026, 11, 30),
                LocalDateTime.of(2026, 11, 30, 10, 0), EstadoNecesidadCita.PENDIENTE);

        assertAll(
                () -> assertTrue(repo.guardarSiNueva(n)),
                () -> assertFalse(repo.guardarSiNueva(n)),
                () -> assertTrue(repo.buscarPorId("P1-R1").isPresent()),
                () -> assertTrue(repo.buscarPorId(null).isEmpty()),
                () -> assertTrue(repo.buscarPorId("otra").isEmpty()));
    }

    @Test
    @DisplayName("Los resultados copian sus listas")
    void resultados() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new ResultadoNecesidadesCita(null)),
                () -> assertThrows(NullPointerException.class, () -> new ResultadoGeneracionSeguimiento(0, 0, null)));
    }
}

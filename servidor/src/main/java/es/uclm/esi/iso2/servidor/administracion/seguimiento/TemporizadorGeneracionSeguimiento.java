package es.uclm.esi.iso2.servidor.administracion.seguimiento;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Temporizador del CU13: llama periódicamente a
 * {@link IGeneracionCitasSeguimientoService#generarNecesidadesVencidas()}. Es el iniciador de sistema del caso
 * de uso (D-34). Un fallo en una ejecución no detiene las siguientes.
 */
public class TemporizadorGeneracionSeguimiento {

    private static final Logger LOGGER = Logger.getLogger(TemporizadorGeneracionSeguimiento.class.getName());

    private final IGeneracionCitasSeguimientoService servicio;
    private ScheduledExecutorService ejecutor;

    public TemporizadorGeneracionSeguimiento(IGeneracionCitasSeguimientoService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio es obligatorio");
    }

    /**
     * Evalúa las prescripciones una vez, ahora, sin esperar al periodo.
     *
     * @return el resumen, o null si la ejecución falló (el fallo no se propaga)
     */
    public ResultadoGeneracionSeguimiento ejecutarUnaVez() {
        try {
            return servicio.generarNecesidadesVencidas();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Falló la generación automática de citas de seguimiento; se reintentará "
                    + "en la siguiente ejecución.", e);
            return null;
        }
    }

    /**
     * Empieza a evaluar cada {@code periodo}, la primera vez pasado un periodo. No hace nada si ya estaba en marcha.
     *
     * @throws IllegalArgumentException si el periodo es nulo, cero o negativo
     */
    public synchronized void iniciar(Duration periodo) {
        if (periodo == null || periodo.isZero() || periodo.isNegative()) {
            throw new IllegalArgumentException("El periodo del temporizador debe ser positivo.");
        }
        if (ejecutor != null) {
            return;
        }
        ejecutor = Executors.newSingleThreadScheduledExecutor(tarea -> {
            Thread hilo = new Thread(tarea, "generacion-citas-seguimiento");
            hilo.setDaemon(true);
            return hilo;
        });
        ejecutor.scheduleAtFixedRate(this::ejecutarUnaVez, periodo.toMillis(), periodo.toMillis(),
                TimeUnit.MILLISECONDS);
    }

    public synchronized boolean estaEnMarcha() {
        return ejecutor != null;
    }

    public synchronized void detener() {
        if (ejecutor != null) {
            ejecutor.shutdownNow();
            ejecutor = null;
        }
    }
}

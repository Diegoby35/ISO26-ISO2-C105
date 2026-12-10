package es.uclm.esi.iso2.servidor.paciente.informes;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;

/**
 * Ejecutor periódico en segundo plano que avisa de los informes recién firmados (CU06, D-49). Lo arranca
 * {@code AplicacionClienteWeb} junto con el servidor y lo para con él, como los temporizadores del CU13 y del CU05.
 * Un fallo en una ejecución se registra y no detiene las siguientes.
 */
public class TemporizadorAvisosInformes implements AutoCloseable {

    private static final Logger LOGGER = Logger.getLogger(TemporizadorAvisosInformes.class.getName());

    private final IAvisosInformesService servicio;
    private final CanalNotificacion canal;
    private ScheduledExecutorService ejecutor;

    /** Con canal null se avisa por la app móvil, que no necesita correo ni teléfono. */
    public TemporizadorAvisosInformes(IAvisosInformesService servicio, CanalNotificacion canal) {
        this.servicio = Objects.requireNonNull(servicio);
        this.canal = canal != null ? canal : CanalNotificacion.APP_MOVIL;
    }

    /**
     * Avisa una vez, ahora, de los informes firmados sin aviso.
     *
     * @return el resumen, o null si la ejecución falló (el fallo se registra y no se propaga)
     */
    public ResultadoProcesamientoAvisos ejecutarUnaVez() {
        try {
            return servicio.procesarInformesDisponibles(canal);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Falló el aviso de informes disponibles; se reintentará en la siguiente "
                    + "ejecución.", e);
            return null;
        }
    }

    /** Empieza a avisar cada {@code periodo}. No hace nada si ya estaba en marcha. */
    public synchronized void iniciar(long retrasoInicial, long periodo, TimeUnit unidad) {
        if (ejecutor != null) {
            return;
        }
        ejecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "temporizador-avisos-informes-cu06");
            t.setDaemon(true);
            return t;
        });
        ejecutor.scheduleAtFixedRate(this::ejecutarUnaVez, retrasoInicial, periodo, unidad);
    }

    public synchronized boolean estaEnMarcha() {
        return ejecutor != null;
    }

    /** Para el temporizador; se puede llamar aunque no esté en marcha. */
    public synchronized void detener() {
        if (ejecutor != null) {
            ejecutor.shutdownNow();
            ejecutor = null;
        }
    }

    @Override
    public void close() {
        detener();
    }
}

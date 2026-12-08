package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Ejecutor periódico en segundo plano para programar y remitir recordatorios de citas próximas (CU05, D-39).
 * Lo arranca {@code AplicacionClienteWeb} junto con el servidor y lo para con él, como el temporizador del CU13.
 * Un fallo en una ejecución se registra y no detiene las siguientes.
 */
public class TemporizadorRecordatoriosCitas implements AutoCloseable {

    private static final Logger LOGGER = Logger.getLogger(TemporizadorRecordatoriosCitas.class.getName());

    private final INotificacionRecordatoriosService servicio;
    private final int antelacionHoras;
    private final CanalNotificacion canalPorDefecto;
    private ScheduledExecutorService ejecutor;

    public TemporizadorRecordatoriosCitas(
            INotificacionRecordatoriosService servicio,
            int antelacionHoras,
            CanalNotificacion canalPorDefecto) {
        this.servicio = Objects.requireNonNull(servicio);
        this.antelacionHoras = antelacionHoras > 0 ? antelacionHoras : NotificacionRecordatoriosServiceImpl.ANTELACION_HORAS_POR_DEFECTO;
        this.canalPorDefecto = canalPorDefecto != null ? canalPorDefecto : CanalNotificacion.APP_MOVIL;
    }

    /**
     * Procesa los recordatorios pendientes una vez, ahora.
     *
     * @return el resumen, o null si la ejecución falló (el fallo se registra y no se propaga)
     */
    public ResultadoProgramacionRecordatorios ejecutarUnaVez() {
        try {
            return servicio.procesarRecordatoriosPendientes(antelacionHoras, canalPorDefecto);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Falló el procesamiento de recordatorios de citas; se reintentará "
                    + "en la siguiente ejecución.", e);
            return null;
        }
    }

    /** Empieza a procesar cada {@code periodo}. No hace nada si ya estaba en marcha. */
    public synchronized void iniciar(long retrasoInicial, long periodo, TimeUnit unidad) {
        if (ejecutor != null) {
            return;
        }
        ejecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "temporizador-recordatorios-cu05");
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

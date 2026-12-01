package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Ejecutor periódico en segundo plano para programar y remitir recordatorios de citas próximas (CU05). */
public class TemporizadorRecordatoriosCitas implements AutoCloseable {

    private final INotificacionRecordatoriosService servicio;
    private final int antelacionHoras;
    private final CanalNotificacion canalPorDefecto;
    private final ScheduledExecutorService ejecutor;

    public TemporizadorRecordatoriosCitas(
            INotificacionRecordatoriosService servicio,
            int antelacionHoras,
            CanalNotificacion canalPorDefecto) {
        this.servicio = Objects.requireNonNull(servicio);
        this.antelacionHoras = antelacionHoras > 0 ? antelacionHoras : NotificacionRecordatoriosServiceImpl.ANTELACION_HORAS_POR_DEFECTO;
        this.canalPorDefecto = canalPorDefecto != null ? canalPorDefecto : CanalNotificacion.APP_MOVIL;
        this.ejecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "temporizador-recordatorios-cu05");
            t.setDaemon(true);
            return t;
        });
    }

    public void iniciar(long retrasoInicial, long periodo, TimeUnit unidad) {
        ejecutor.scheduleAtFixedRate(() -> {
            try {
                servicio.procesarRecordatoriosPendientes(antelacionHoras, canalPorDefecto);
            } catch (RuntimeException ignored) {
            }
        }, retrasoInicial, periodo, unidad);
    }

    @Override
    public void close() {
        ejecutor.shutdownNow();
    }
}
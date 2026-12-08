package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.paciente.notificaciones.INotificacionRecordatoriosService;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoInstruccionesPreparacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoNotificacionCita;

import java.util.List;
import java.util.Objects;

/**
 * Controlador del CU05 en el cliente web (D-43): el paciente consulta su buzón de recordatorios y las
 * instrucciones de una cita, y marca un recordatorio como leído. Programar y remitir los recordatorios lo hace el
 * sistema con su temporizador, no el paciente. No valida reglas de negocio: eso lo hace el servidor (D-13).
 */
public class NotificacionesControlador {

    static final String MARCADA_COMO_LEIDA = "Recordatorio marcado como leído.";

    private final INotificacionRecordatoriosService servicio;

    public NotificacionesControlador(INotificacionRecordatoriosService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /** Buzón del paciente y, si se indica una cita, sus instrucciones de preparación. Solo lee. */
    public RespuestaNotificaciones consultarBuzonPaciente(String idPaciente, String idCitaDetalle) {
        String paciente = idPaciente == null ? "" : idPaciente.trim();
        String cita = idCitaDetalle == null || idCitaDetalle.isBlank() ? null : idCitaDetalle.trim();
        try {
            List<ResultadoNotificacionCita> lista = servicio.recibirRecordatorios(paciente, paciente);
            ResultadoInstruccionesPreparacion instrucciones = null;
            String error = null;
            if (cita != null) {
                try {
                    instrucciones = servicio.consultarInstruccionesPreparacion(paciente, paciente, cita);
                } catch (RuntimeException ex) {
                    error = ex.getMessage();
                }
            }
            return new RespuestaNotificaciones(paciente, cita, lista, instrucciones, null, error);
        } catch (RuntimeException ex) {
            return new RespuestaNotificaciones(paciente, cita, List.of(), null, null, ex.getMessage());
        }
    }

    /** Marca un recordatorio del paciente como leído y vuelve a mostrar su buzón. */
    public RespuestaNotificaciones marcarComoLeida(String idPaciente, String idNotificacion) {
        String paciente = idPaciente == null ? "" : idPaciente.trim();
        try {
            servicio.marcarComoLeida(paciente, idNotificacion);
        } catch (RuntimeException ex) {
            RespuestaNotificaciones buzon = consultarBuzonPaciente(paciente, null);
            return new RespuestaNotificaciones(paciente, null, buzon.recordatorios(), null, null, ex.getMessage());
        }
        RespuestaNotificaciones buzon = consultarBuzonPaciente(paciente, null);
        return new RespuestaNotificaciones(paciente, null, buzon.recordatorios(), null, MARCADA_COMO_LEIDA,
                buzon.mensajeError());
    }
}

package es.uclm.esi.iso2.cliente.web.paciente.cancelaciones;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.paciente.cancelaciones.RespuestaCancelacionesPaciente.TipoError;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.DatosSolicitudCancelacion;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ICancelacionCitasPacienteService;

/**
 * Controlador del CU04 en el cliente web. Solo depende de {@link ICancelacionCitasPacienteService} (D-13): pasa
 * los datos del formulario al servidor y traduce sus excepciones a {@link TipoError}. No valida reglas de negocio.
 */
public class CancelacionesPacienteControlador {

    private final ICancelacionCitasPacienteService servicio;

    public CancelacionesPacienteControlador(ICancelacionCitasPacienteService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de cancelación de citas es obligatorio");
    }

    /** Citas pendientes y canceladas del paciente. */
    public RespuestaCancelacionesPaciente consultarAgenda(String idPaciente) {
        return llamar(() -> RespuestaCancelacionesPaciente.conAgenda(servicio.consultarAgenda(vacioANull(idPaciente))));
    }

    /** Solicita cancelar una cita con el motivo indicado. */
    public RespuestaCancelacionesPaciente solicitarCancelacion(String idPaciente, String idCita, String motivo) {
        DatosSolicitudCancelacion datos = new DatosSolicitudCancelacion(vacioANull(idCita), vacioANull(motivo));
        return llamar(() -> RespuestaCancelacionesPaciente.conSolicitud(
                servicio.solicitarCancelacion(vacioANull(idPaciente), datos)));
    }

    private static RespuestaCancelacionesPaciente llamar(Supplier<RespuestaCancelacionesPaciente> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaCancelacionesPaciente.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaCancelacionesPaciente.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaCancelacionesPaciente.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

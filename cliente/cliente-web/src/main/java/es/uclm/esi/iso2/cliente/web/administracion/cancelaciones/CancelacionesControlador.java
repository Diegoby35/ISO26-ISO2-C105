package es.uclm.esi.iso2.cliente.web.administracion.cancelaciones;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administracion.cancelaciones.RespuestaCancelaciones.TipoError;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.DatosCancelacion;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ICancelacionCitasService;

/**
 * Controlador del CU26 en el cliente web. Solo depende de {@link ICancelacionCitasService} (D-13): pasa los datos
 * del formulario al servidor y traduce sus excepciones a {@link TipoError}. No valida reglas de negocio.
 */
public class CancelacionesControlador {

    private final ICancelacionCitasService servicio;

    public CancelacionesControlador(ICancelacionCitasService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de cancelación de citas es obligatorio");
    }

    /** Citas cancelables y cancelaciones de un paciente. */
    public RespuestaCancelaciones consultar(String idAdministrativo, String idPaciente) {
        return llamar(() -> RespuestaCancelaciones.conCitas(
                servicio.consultarCitasPaciente(idAdministrativo, vacioANull(idPaciente))));
    }

    /** Cancela una cita con el motivo indicado. */
    public RespuestaCancelaciones cancelar(String idAdministrativo, String idCita, String motivo) {
        DatosCancelacion datos = new DatosCancelacion(vacioANull(idCita), vacioANull(motivo));
        return llamar(() -> RespuestaCancelaciones.conCancelacion(servicio.cancelarCita(idAdministrativo, datos)));
    }

    private static RespuestaCancelaciones llamar(Supplier<RespuestaCancelaciones> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaCancelaciones.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaCancelaciones.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaCancelaciones.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

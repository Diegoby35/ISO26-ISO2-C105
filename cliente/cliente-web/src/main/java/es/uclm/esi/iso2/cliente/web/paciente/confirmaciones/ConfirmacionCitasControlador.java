package es.uclm.esi.iso2.cliente.web.paciente.confirmaciones;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.paciente.confirmaciones.RespuestaConfirmacionCitas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.IConfirmacionCitasService;

/**
 * Controlador del CU02 en el cliente web. Solo depende de {@link IConfirmacionCitasService} (D-13): pasa las
 * citas elegidas al servidor y traduce sus excepciones a {@link TipoError}. No valida reglas de negocio.
 */
public class ConfirmacionCitasControlador {

    private final IConfirmacionCitasService servicio;

    public ConfirmacionCitasControlador(IConfirmacionCitasService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de confirmación de citas es obligatorio");
    }

    /** Citas pendientes del paciente, con su confirmación. */
    public RespuestaConfirmacionCitas consultarAgenda(String idPaciente) {
        return llamar(() -> RespuestaConfirmacionCitas.conAgenda(servicio.consultarAgenda(vacioANull(idPaciente))));
    }

    /** Confirma las citas elegidas (todas o ninguna). */
    public RespuestaConfirmacionCitas confirmar(String idPaciente, List<String> idsCitas) {
        List<String> elegidas = idsCitas == null ? List.of() : List.copyOf(idsCitas);
        return llamar(() -> RespuestaConfirmacionCitas.conConfirmacion(
                servicio.confirmar(vacioANull(idPaciente), elegidas)));
    }

    private static RespuestaConfirmacionCitas llamar(Supplier<RespuestaConfirmacionCitas> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaConfirmacionCitas.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaConfirmacionCitas.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaConfirmacionCitas.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

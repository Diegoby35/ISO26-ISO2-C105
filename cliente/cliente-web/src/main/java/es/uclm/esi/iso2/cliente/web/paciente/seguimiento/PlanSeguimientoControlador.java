package es.uclm.esi.iso2.cliente.web.paciente.seguimiento;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.paciente.seguimiento.RespuestaPlanSeguimiento.TipoError;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.IPlanSeguimientoService;

/**
 * Controlador del CU10 en el cliente web. Solo depende de {@link IPlanSeguimientoService} (D-13): pasa el paciente
 * al servidor y traduce sus excepciones a {@link TipoError}. No calcula fechas ni decide qué puede ver el paciente.
 */
public class PlanSeguimientoControlador {

    private final IPlanSeguimientoService servicio;

    public PlanSeguimientoControlador(IPlanSeguimientoService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio del plan de seguimiento es obligatorio");
    }

    /** Plan de seguimiento del paciente. */
    public RespuestaPlanSeguimiento consultarPlan(String idPaciente) {
        return llamar(() -> RespuestaPlanSeguimiento.conPlan(servicio.consultarPlan(vacioANull(idPaciente))));
    }

    private static RespuestaPlanSeguimiento llamar(Supplier<RespuestaPlanSeguimiento> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaPlanSeguimiento.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaPlanSeguimiento.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaPlanSeguimiento.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

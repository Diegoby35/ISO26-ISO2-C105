package es.uclm.esi.iso2.cliente.web.paciente.seguimiento;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.seguimiento.ResultadoPlanSeguimiento;

/**
 * Resultado o error que el controlador del CU10 devuelve a la vista.
 */
public record RespuestaPlanSeguimiento(ResultadoPlanSeguimiento plan, TipoError error, String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaPlanSeguimiento conPlan(ResultadoPlanSeguimiento plan) {
        return new RespuestaPlanSeguimiento(Objects.requireNonNull(plan, "El plan es obligatorio"), null, null);
    }

    public static RespuestaPlanSeguimiento error(TipoError tipo, String mensaje) {
        return new RespuestaPlanSeguimiento(null, Objects.requireNonNull(tipo, "El tipo de error es obligatorio"),
                mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}

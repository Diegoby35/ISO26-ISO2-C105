package es.uclm.esi.iso2.cliente.web.administracion.seguimiento;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoGeneracionSeguimiento;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoNecesidadesCita;

/**
 * Resultado o error devuelto a la vista por el controlador del CU13.
 */
public record RespuestaSeguimientoCitas(
        ResultadoNecesidadesCita pendientes,
        ResultadoGeneracionSeguimiento generacion,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaSeguimientoCitas conPendientes(ResultadoNecesidadesCita pendientes) {
        return new RespuestaSeguimientoCitas(Objects.requireNonNull(pendientes), null, null, null);
    }

    public static RespuestaSeguimientoCitas conGeneracion(ResultadoGeneracionSeguimiento generacion) {
        return new RespuestaSeguimientoCitas(null, Objects.requireNonNull(generacion), null, null);
    }

    public static RespuestaSeguimientoCitas error(TipoError tipo, String mensaje) {
        return new RespuestaSeguimientoCitas(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}

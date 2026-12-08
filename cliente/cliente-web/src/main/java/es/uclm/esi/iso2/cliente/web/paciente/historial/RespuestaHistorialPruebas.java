package es.uclm.esi.iso2.cliente.web.paciente.historial;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoDetallePrueba;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoHistorialPruebas;

/**
 * Resultado o error que el controlador del CU07 devuelve a la vista.
 */
public record RespuestaHistorialPruebas(
        ResultadoHistorialPruebas historial,
        ResultadoDetallePrueba detalle,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaHistorialPruebas conHistorial(ResultadoHistorialPruebas historial) {
        return new RespuestaHistorialPruebas(Objects.requireNonNull(historial), null, null, null);
    }

    public static RespuestaHistorialPruebas conDetalle(ResultadoDetallePrueba detalle) {
        return new RespuestaHistorialPruebas(null, Objects.requireNonNull(detalle), null, null);
    }

    public static RespuestaHistorialPruebas error(TipoError tipo, String mensaje) {
        return new RespuestaHistorialPruebas(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}

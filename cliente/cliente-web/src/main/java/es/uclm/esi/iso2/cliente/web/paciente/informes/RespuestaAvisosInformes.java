package es.uclm.esi.iso2.cliente.web.paciente.informes;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.informes.ResultadoAvisoInforme;

/**
 * Resultado o error que el controlador del CU06 devuelve a la vista. Si falla una acción (marcar como leído), trae
 * el error y, si se han podido leer, los avisos del paciente, para que la pantalla no se quede vacía.
 */
public record RespuestaAvisosInformes(
        List<ResultadoAvisoInforme> avisos,
        String mensajeExito,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public RespuestaAvisosInformes {
        avisos = avisos == null ? null : List.copyOf(avisos);
    }

    public static RespuestaAvisosInformes correcta(List<ResultadoAvisoInforme> avisos) {
        return new RespuestaAvisosInformes(Objects.requireNonNull(avisos), null, null, null);
    }

    public static RespuestaAvisosInformes correcta(List<ResultadoAvisoInforme> avisos, String mensajeExito) {
        return new RespuestaAvisosInformes(Objects.requireNonNull(avisos), mensajeExito, null, null);
    }

    public static RespuestaAvisosInformes error(TipoError tipo, String mensaje) {
        return new RespuestaAvisosInformes(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    /** El error de una acción junto con los avisos que se han podido leer después. */
    public RespuestaAvisosInformes conAvisos(List<ResultadoAvisoInforme> lista) {
        return new RespuestaAvisosInformes(lista, null, error, mensajeError);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}

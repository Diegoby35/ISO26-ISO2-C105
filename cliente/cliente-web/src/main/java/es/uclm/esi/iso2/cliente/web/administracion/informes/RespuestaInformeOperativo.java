package es.uclm.esi.iso2.cliente.web.administracion.informes;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo;

/**
 * Resultado o error que el controlador del CU31 devuelve a la vista.
 */
public record RespuestaInformeOperativo(ResultadoInformeOperativo informe, TipoError error, String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaInformeOperativo correcta(ResultadoInformeOperativo informe) {
        return new RespuestaInformeOperativo(Objects.requireNonNull(informe), null, null);
    }

    public static RespuestaInformeOperativo error(TipoError tipo, String mensaje) {
        return new RespuestaInformeOperativo(null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}

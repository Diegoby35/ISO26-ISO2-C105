package es.uclm.esi.iso2.cliente.web.administracion.listaespera;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.listaespera.ResultadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.ResultadoListaEspera;

/**
 * Resultado o error devuelto a la vista por el controlador del CU28.
 */
public record RespuestaListaEspera(
        ResultadoListaEspera lista,
        ResultadoEntradaListaEspera entrada,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaListaEspera conLista(ResultadoListaEspera lista) {
        return new RespuestaListaEspera(Objects.requireNonNull(lista), null, null, null);
    }

    public static RespuestaListaEspera conEntrada(ResultadoEntradaListaEspera entrada) {
        return new RespuestaListaEspera(null, Objects.requireNonNull(entrada), null, null);
    }

    public static RespuestaListaEspera error(TipoError tipo, String mensaje) {
        return new RespuestaListaEspera(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}

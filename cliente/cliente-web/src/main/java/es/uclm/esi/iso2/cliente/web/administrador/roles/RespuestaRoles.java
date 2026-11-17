package es.uclm.esi.iso2.cliente.web.administrador.roles;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.Usuario;

/**
 * Lo que el controlador devuelve a la vista: los usuarios que devuelve el servidor, con un aviso si se
 * acaba de hacer una operación, o un error comprensible.
 *
 * @param usuarios  usuarios devueltos por el servidor; null si hubo error
 * @param aviso     confirmación de la última operación; null si solo se ha buscado
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el administrador; null si fue correcta
 */
public record RespuestaRoles(List<Usuario> usuarios, String aviso, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos, de datos y de estado, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaRoles correcta(List<Usuario> usuarios, String aviso) {
        return new RespuestaRoles(List.copyOf(usuarios), aviso, null, null);
    }

    public static RespuestaRoles error(TipoError tipo, String mensaje) {
        return new RespuestaRoles(null, null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return usuarios != null;
    }
}

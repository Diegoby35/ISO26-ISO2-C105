package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoGestionSolicitud;

/**
 * Lo que el controlador del CU14 devuelve a la vista: las solicitudes que devuelve el servidor (la lista
 * del médico, o una sola tras consultarla, modificarla o eliminarla) o un error comprensible.
 *
 * @param solicitudes solicitudes devueltas por el servidor; null si hubo error
 * @param tipoError   tipo de error; null si fue correcta
 * @param mensaje     mensaje para el médico; null si fue correcta
 */
public record RespuestaGestionSolicitudes(List<ResultadoGestionSolicitud> solicitudes, TipoError tipoError,
                                          String mensaje) {

    /** Las tres excepciones estándar del servidor (GUIA_DESARROLLO_CU.md, 7.3). */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaGestionSolicitudes correcta(List<ResultadoGestionSolicitud> solicitudes) {
        return new RespuestaGestionSolicitudes(List.copyOf(solicitudes), null, null);
    }

    public static RespuestaGestionSolicitudes correcta(ResultadoGestionSolicitud solicitud) {
        return correcta(List.of(solicitud));
    }

    public static RespuestaGestionSolicitudes error(TipoError tipo, String mensaje) {
        return new RespuestaGestionSolicitudes(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return solicitudes != null;
    }

    /** La solicitud de una respuesta sobre una sola solicitud (consultar, modificar o eliminar). */
    public ResultadoGestionSolicitud solicitud() {
        return solicitudes.get(0);
    }
}

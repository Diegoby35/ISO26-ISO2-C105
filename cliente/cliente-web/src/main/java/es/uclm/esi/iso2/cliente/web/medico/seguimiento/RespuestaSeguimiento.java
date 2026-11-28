package es.uclm.esi.iso2.cliente.web.medico.seguimiento;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.medico.seguimiento.ResultadoPrescripcion;

/**
 * Lo que el controlador del CU12 devuelve a la vista: la prescripción registrada, la lista de prescripciones
 * de un paciente o un error comprensible.
 *
 * @param resultado      prescripción registrada; null si no es una prescripción correcta
 * @param prescripciones prescripciones consultadas; null si no es una consulta correcta
 * @param tipoError      tipo de error; null si fue correcta
 * @param mensaje        mensaje para el médico; null si fue correcta
 */
public record RespuestaSeguimiento(ResultadoPrescripcion resultado, List<ResultadoPrescripcion> prescripciones,
                                   TipoError tipoError, String mensaje) {

    /** Las tres excepciones estándar del servidor (sección 3 de la guía). */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaSeguimiento correcta(ResultadoPrescripcion resultado) {
        return new RespuestaSeguimiento(Objects.requireNonNull(resultado), null, null, null);
    }

    public static RespuestaSeguimiento listado(List<ResultadoPrescripcion> prescripciones) {
        return new RespuestaSeguimiento(null, List.copyOf(prescripciones), null, null);
    }

    public static RespuestaSeguimiento error(TipoError tipo, String mensaje) {
        return new RespuestaSeguimiento(null, null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return tipoError == null;
    }
}

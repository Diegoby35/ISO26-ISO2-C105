package es.uclm.esi.iso2.cliente.web.paciente.citas;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.citas.ResultadoCitasProgramadas;

/**
 * Lo que el controlador del CU01 devuelve a la vista: las citas del servidor o un error comprensible.
 *
 * @param citas     citas del paciente; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el paciente; null si fue correcta
 */
public record RespuestaCitasPaciente(ResultadoCitasProgramadas citas, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos y de datos, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION
    }

    public static RespuestaCitasPaciente correcta(ResultadoCitasProgramadas citas) {
        return new RespuestaCitasPaciente(Objects.requireNonNull(citas), null, null);
    }

    public static RespuestaCitasPaciente error(TipoError tipo, String mensaje) {
        return new RespuestaCitasPaciente(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return citas != null;
    }
}

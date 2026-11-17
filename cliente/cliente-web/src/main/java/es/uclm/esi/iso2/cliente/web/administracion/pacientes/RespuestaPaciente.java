package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/** Respuesta del controlador web: fichas o información de error para la vista. */
public record RespuestaPaciente(
        List<FichaPaciente> pacientes,
        FichaPaciente paciente,
        TipoError tipoError,
        String mensaje) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaPaciente lista(List<FichaPaciente> pacientes) {
        return new RespuestaPaciente(List.copyOf(pacientes), null, null, null);
    }

    public static RespuestaPaciente correcta(FichaPaciente paciente, String mensaje) {
        return new RespuestaPaciente(List.of(), Objects.requireNonNull(paciente), null, mensaje);
    }

    public static RespuestaPaciente error(TipoError tipo, String mensaje) {
        return new RespuestaPaciente(List.of(), null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return tipoError == null;
    }
}

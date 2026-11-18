package es.uclm.esi.iso2.cliente.web.medico.agendas;

import java.util.Objects;

import es.uclm.esi.iso2.cliente.web.medico.agendas.RespuestaAgenda.TipoError;
import es.uclm.esi.iso2.servidor.medico.agendas.ResultadoConsultaAgendas;

/**
 * Lo que el controlador del CU17 devuelve a la vista: las agendas que devuelve el servidor o un error
 * comprensible. Usa los mismos tipos de error que el CU16, con el que comparte paquete.
 *
 * @param resultado agendas devueltas por el servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el médico; null si fue correcta
 */
public record RespuestaConsultaAgendas(ResultadoConsultaAgendas resultado, TipoError tipoError, String mensaje) {

    public static RespuestaConsultaAgendas correcta(ResultadoConsultaAgendas resultado) {
        return new RespuestaConsultaAgendas(Objects.requireNonNull(resultado), null, null);
    }

    public static RespuestaConsultaAgendas error(TipoError tipo, String mensaje) {
        return new RespuestaConsultaAgendas(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}

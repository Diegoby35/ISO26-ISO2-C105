package es.uclm.esi.iso2.cliente.web.medico.agendas;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.medico.agendas.RespuestaAgenda.TipoError;
import es.uclm.esi.iso2.servidor.medico.agendas.DatosHueco;
import es.uclm.esi.iso2.servidor.medico.agendas.IGestionAgendasService;

/**
 * Controlador del CU16 en el cliente web. Convierte el texto que introduce el médico, llama al
 * contrato del servidor y traduce el resultado o el error a una {@link RespuestaAgenda} para la vista.
 * No sustituye las validaciones ni los permisos del servidor (D-13).
 */
public class AgendasControlador {

    private final IGestionAgendasService servicio;

    public AgendasControlador(IGestionAgendasService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaAgenda verAgenda(String idMedico, String idAgenda) {
        return llamar(() -> RespuestaAgenda.correcta(servicio.consultarAgenda(idMedico, idAgenda)));
    }

    public RespuestaAgenda bloquear(String idMedico, String idAgenda, String hora, String motivo) {
        return llamar(() -> RespuestaAgenda.correcta(
                servicio.bloquearHueco(idMedico, new DatosHueco(idAgenda, aHora(hora), motivo))));
    }

    public RespuestaAgenda desbloquear(String idMedico, String idAgenda, String hora) {
        return llamar(() -> RespuestaAgenda.correcta(
                servicio.desbloquearHueco(idMedico, new DatosHueco(idAgenda, aHora(hora), null))));
    }

    private static RespuestaAgenda llamar(Supplier<RespuestaAgenda> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaAgenda.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaAgenda.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaAgenda.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Hora en formato HH:MM; si no se reconoce se envía null y es el servidor quien la rechaza. */
    private static LocalTime aHora(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}

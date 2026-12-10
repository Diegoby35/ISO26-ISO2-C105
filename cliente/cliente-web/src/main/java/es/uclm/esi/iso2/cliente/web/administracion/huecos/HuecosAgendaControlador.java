package es.uclm.esi.iso2.cliente.web.administracion.huecos;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administracion.huecos.RespuestaHuecosAgenda.TipoError;
import es.uclm.esi.iso2.servidor.administracion.huecos.DatosAsignarHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.IGestionHuecosAgendaService;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Controlador del CU30 en el cliente web. Convierte el texto de la petición a los DTO del servidor,
 * llama a {@link IGestionHuecosAgendaService} y traduce las excepciones estándar a {@link TipoError} (D-13).
 */
public class HuecosAgendaControlador {

    private final IGestionHuecosAgendaService servicio;

    public HuecosAgendaControlador(IGestionHuecosAgendaService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de gestión de huecos es obligatorio");
    }

    public RespuestaHuecosAgenda consultar(String idAdministrativo, String modalidadTexto) {
        Modalidad modalidad = aModalidad(modalidadTexto);
        return llamar(() -> RespuestaHuecosAgenda.conConsulta(
                servicio.consultarHuecosDisponibles(idAdministrativo, modalidad)));
    }

    public RespuestaHuecosAgenda asignar(String idAdministrativo, String idAgenda, String horaTexto, String idEntrada) {
        DatosAsignarHueco datos = new DatosAsignarHueco(
                vacioANull(idAgenda),
                aHora(horaTexto),
                vacioANull(idEntrada));
        return llamar(() -> RespuestaHuecosAgenda.conAsignacion(
                servicio.asignarHueco(idAdministrativo, datos)));
    }

    private static RespuestaHuecosAgenda llamar(Supplier<RespuestaHuecosAgenda> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaHuecosAgenda.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaHuecosAgenda.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaHuecosAgenda.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static Modalidad aModalidad(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Modalidad.valueOf(texto.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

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

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

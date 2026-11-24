package es.uclm.esi.iso2.cliente.web.administracion.agendas;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administracion.agendas.RespuestaAgendaDiaria.TipoError;
import es.uclm.esi.iso2.servidor.administracion.agendas.DatosCrearEvento;
import es.uclm.esi.iso2.servidor.administracion.agendas.DatosModificarEvento;
import es.uclm.esi.iso2.servidor.administracion.agendas.IGestionAgendaDiariaService;
import es.uclm.esi.iso2.servidor.agenda.medico.TipoEvento;

/**
 * Controlador del CU27 en el cliente web.
 * Convierte texto de formularios a DTOs del servidor y delega en {@link IGestionAgendaDiariaService}.
 */
public class AgendaDiariaControlador {

    private final IGestionAgendaDiariaService servicio;

    public AgendaDiariaControlador(IGestionAgendaDiariaService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio es obligatorio");
    }

    public RespuestaAgendaDiaria consultar(String idAdministrativo, String idDoctor, String fechaTexto) {
        return llamar(() -> RespuestaAgendaDiaria.lista(
                servicio.consultarAgendaDiaria(idAdministrativo, vacioANull(idDoctor), aFecha(fechaTexto))
        ));
    }

    public RespuestaAgendaDiaria consultarEvento(String idAdministrativo, String idEvento) {
        return llamar(() -> RespuestaAgendaDiaria.detalle(
                servicio.consultarEvento(idAdministrativo, vacioANull(idEvento))
        ));
    }

    public RespuestaAgendaDiaria crear(String idAdministrativo, FormularioEvento form) {
        if (form == null) {
            return RespuestaAgendaDiaria.error(TipoError.VALIDACION, "No se han recibido los datos del formulario.");
        }
        DatosCrearEvento datos = new DatosCrearEvento(
                vacioANull(form.idDoctor()),
                aFecha(form.fecha()),
                aHora(form.horaInicio()),
                aHora(form.horaFin()),
                aTipo(form.tipo()),
                vacioANull(form.descripcion())
        );
        return llamar(() -> RespuestaAgendaDiaria.detalle(servicio.crearEvento(idAdministrativo, datos)));
    }

    public RespuestaAgendaDiaria modificar(String idAdministrativo, String idEvento, FormularioEvento form) {
        if (form == null) {
            return RespuestaAgendaDiaria.error(TipoError.VALIDACION, "No se han recibido los datos del formulario.");
        }
        DatosModificarEvento datos = new DatosModificarEvento(
                vacioANull(idEvento),
                aHora(form.horaInicio()),
                aHora(form.horaFin()),
                aTipo(form.tipo()),
                vacioANull(form.descripcion())
        );
        return llamar(() -> RespuestaAgendaDiaria.detalle(servicio.modificarEvento(idAdministrativo, datos)));
    }

    private static RespuestaAgendaDiaria llamar(Supplier<RespuestaAgendaDiaria> accion) {
        try {
            return accion.get();
        } catch (SecurityException e) {
            return RespuestaAgendaDiaria.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaAgendaDiaria.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaAgendaDiaria.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static LocalDate aFecha(String texto) {
        if (texto == null || texto.isBlank()) return null;
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static LocalTime aHora(String texto) {
        if (texto == null || texto.isBlank()) return null;
        try {
            return LocalTime.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static TipoEvento aTipo(String texto) {
        if (texto == null || texto.isBlank()) return null;
        try {
            return TipoEvento.valueOf(texto.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

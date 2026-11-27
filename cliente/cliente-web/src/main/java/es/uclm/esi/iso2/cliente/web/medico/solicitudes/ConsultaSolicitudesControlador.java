package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;

import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaGestionSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IConsultaSolicitudesService;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;

/** Controlador web del CU15; convierte filtros y delega permisos y reglas al servidor. */
public class ConsultaSolicitudesControlador {

    private final IConsultaSolicitudesService servicio;

    public ConsultaSolicitudesControlador(IConsultaSolicitudesService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaConsultaSolicitudes consultar(FormularioConsultaSolicitudes formulario) {
        try {
            return RespuestaConsultaSolicitudes.correcta(servicio.consultarSolicitudes(
                    formulario.idMedico(), formulario.filtroPaciente(), aFecha(formulario.fechaInicio()),
                    aFecha(formulario.fechaFin()), aEstado(formulario.estado())));
        } catch (SecurityException e) {
            return RespuestaConsultaSolicitudes.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaConsultaSolicitudes.error(TipoError.VALIDACION, e.getMessage());
        }
    }

    private static LocalDate aFecha(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static EstadoSolicitud aEstado(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return EstadoSolicitud.valueOf(texto.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}

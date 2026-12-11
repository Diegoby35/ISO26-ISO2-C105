package es.uclm.esi.iso2.cliente.web.paciente.cambios;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.paciente.cambios.RespuestaCambiosCitas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.cambios.DatosSolicitudCambio;
import es.uclm.esi.iso2.servidor.paciente.cambios.FranjaHoraria;
import es.uclm.esi.iso2.servidor.paciente.cambios.ISolicitudCambioCitasService;
import es.uclm.esi.iso2.servidor.paciente.cambios.PreferenciaCambio;

/**
 * Controlador del CU03 en el cliente web. Solo depende de {@link ISolicitudCambioCitasService} (D-13): convierte
 * el formulario en {@link DatosSolicitudCambio} y traduce las excepciones del servidor a {@link TipoError}. No
 * valida reglas de negocio: una fila de opciones vacía se omite, y un día o una franja que no entiende se envía
 * como null para que el servidor diga qué falta.
 */
public class CambiosCitasControlador {

    private final ISolicitudCambioCitasService servicio;

    public CambiosCitasControlador(ISolicitudCambioCitasService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de solicitud de cambio de citas es obligatorio");
    }

    /** Citas pendientes y solicitudes de cambio del paciente. */
    public RespuestaCambiosCitas consultarAgenda(String idPaciente) {
        return llamar(() -> RespuestaCambiosCitas.conAgenda(servicio.consultarAgenda(vacioANull(idPaciente))));
    }

    /** Pide el cambio de una cita con lo escrito en el formulario. */
    public RespuestaCambiosCitas solicitarCambio(String idPaciente, FormularioCambio formulario) {
        List<PreferenciaCambio> preferencias = new ArrayList<>();
        for (int i = 0; i < FormularioCambio.OPCIONES; i++) {
            String fecha = vacioANull(formulario.fechas().get(i));
            String franja = vacioANull(formulario.franjas().get(i));
            if (fecha != null || franja != null) {
                preferencias.add(new PreferenciaCambio(fecha(fecha), franja(franja)));
            }
        }
        DatosSolicitudCambio datos = new DatosSolicitudCambio(vacioANull(formulario.idCita()),
                vacioANull(formulario.motivo()), preferencias);
        return llamar(() -> RespuestaCambiosCitas.conSolicitud(servicio.solicitarCambio(vacioANull(idPaciente), datos)));
    }

    private static LocalDate fecha(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static FranjaHoraria franja(String texto) {
        if (texto == null) {
            return null;
        }
        for (FranjaHoraria franja : FranjaHoraria.values()) {
            if (franja.name().equals(texto)) {
                return franja;
            }
        }
        return null;
    }

    private static RespuestaCambiosCitas llamar(Supplier<RespuestaCambiosCitas> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaCambiosCitas.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaCambiosCitas.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaCambiosCitas.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

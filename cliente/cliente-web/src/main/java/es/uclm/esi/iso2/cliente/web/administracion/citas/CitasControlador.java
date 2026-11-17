package es.uclm.esi.iso2.cliente.web.administracion.citas;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administracion.citas.RespuestaCitas.TipoError;
import es.uclm.esi.iso2.servidor.administracion.citas.DatosCrearCita;
import es.uclm.esi.iso2.servidor.administracion.citas.IGestionCitasAdminService;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Controlador del CU25 en el cliente web. Convierte el texto que introduce el administrativo, llama al
 * contrato del servidor y traduce el resultado o el error a una {@link RespuestaCitas} para la vista.
 * No sustituye las validaciones ni los permisos del servidor (D-13).
 */
public class CitasControlador {

    private final IGestionCitasAdminService servicio;

    public CitasControlador(IGestionCitasAdminService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaCitas programar(String idAdministrativo, FormularioCita formulario) {
        if (formulario == null) {
            return RespuestaCitas.error(TipoError.VALIDACION, "No se han recibido los datos del formulario.");
        }
        DatosCrearCita datos = new DatosCrearCita(formulario.idPaciente(), aTipo(formulario.tipoCita()),
                vacioANull(formulario.idDoctor()), vacioANull(formulario.idSalaOEquipo()),
                aFechaHora(formulario.fechaHora()));
        return llamar(() -> RespuestaCitas.correcta(servicio.programarCita(idAdministrativo, datos)));
    }

    public RespuestaCitas reprogramar(String idAdministrativo, String idCita, String nuevaFechaHora) {
        return llamar(() -> RespuestaCitas.correcta(
                servicio.reprogramarCita(idAdministrativo, idCita, aFechaHora(nuevaFechaHora))));
    }

    public RespuestaCitas marcarRealizada(String idAdministrativo, String idCita) {
        return llamar(() -> RespuestaCitas.correcta(servicio.marcarCitaRealizada(idAdministrativo, idCita)));
    }

    public RespuestaCitas cancelar(String idAdministrativo, String idCita) {
        return llamar(() -> RespuestaCitas.correcta(servicio.cancelarCita(idAdministrativo, idCita)));
    }

    public RespuestaCitas consultar(String idAdministrativo, String idCita) {
        return llamar(() -> RespuestaCitas.correcta(servicio.consultarCita(idAdministrativo, idCita)));
    }

    public RespuestaCitas historial(String idAdministrativo, String idPaciente) {
        return llamar(() -> RespuestaCitas.correcta(servicio.consultarHistorialPaciente(idAdministrativo, idPaciente)));
    }

    private static RespuestaCitas llamar(Supplier<RespuestaCitas> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaCitas.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaCitas.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaCitas.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Tipo de cita; si no se reconoce se envía null y es el servidor quien lo rechaza. */
    private static TipoCita aTipo(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return TipoCita.valueOf(texto.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Fecha y hora ISO (aaaa-mm-ddThh:mm); si no se reconoce se envía null y es el servidor quien la rechaza. */
    private static LocalDateTime aFechaHora(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Un campo opcional vacío significa "sin valor", no un identificador en blanco. */
    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

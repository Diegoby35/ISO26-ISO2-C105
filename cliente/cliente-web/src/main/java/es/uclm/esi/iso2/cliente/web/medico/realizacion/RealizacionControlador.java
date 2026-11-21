package es.uclm.esi.iso2.cliente.web.medico.realizacion;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.cliente.web.medico.realizacion.RespuestaRealizacion.TipoError;
import es.uclm.esi.iso2.servidor.medico.realizacion.DatosRealizacion;
import es.uclm.esi.iso2.servidor.medico.realizacion.IRegistroRealizacionService;

/**
 * Controlador del CU20 en el cliente web. Convierte lo que escribe el médico, llama al contrato del servidor
 * y traduce el resultado o el error a una {@link RespuestaRealizacion} para la vista. No sustituye las
 * validaciones ni los permisos del servidor (D-13).
 */
public class RealizacionControlador {

    private final IRegistroRealizacionService servicio;

    public RealizacionControlador(IRegistroRealizacionService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaRealizacion verCita(String idMedico, String idCita) {
        return llamar(() -> RespuestaRealizacion.correcta(servicio.consultarCita(idMedico, idCita)));
    }

    public RespuestaRealizacion registrar(FormularioRealizacion formulario) {
        DatosRealizacion datos = new DatosRealizacion(formulario.idCita(), aFechaHora(formulario.fechaHora()),
                formulario.observaciones(), marcada(formulario.preparacion()), marcada(formulario.consentimiento()));
        return llamar(() -> RespuestaRealizacion.correcta(servicio.registrarRealizacion(formulario.idMedico(), datos)));
    }

    private static RespuestaRealizacion llamar(Supplier<RespuestaRealizacion> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaRealizacion.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaRealizacion.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaRealizacion.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Fecha y hora en formato ISO; si no se reconoce se envía null y es el servidor quien la rechaza. */
    private static LocalDateTime aFechaHora(String texto) {
        if (UtilidadesHttp.estaVacio(texto)) {
            return null;
        }
        try {
            return LocalDateTime.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Una casilla marcada envía un valor; si no está marcada, el campo no llega o llega vacío. */
    private static boolean marcada(String valor) {
        return !UtilidadesHttp.estaVacio(valor);
    }
}

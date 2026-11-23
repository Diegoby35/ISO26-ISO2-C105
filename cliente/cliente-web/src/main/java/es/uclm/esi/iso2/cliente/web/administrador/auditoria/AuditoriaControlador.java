package es.uclm.esi.iso2.cliente.web.administrador.auditoria;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

import es.uclm.esi.iso2.cliente.web.administrador.auditoria.RespuestaAuditoria.TipoError;
import es.uclm.esi.iso2.servidor.administrador.auditoria.DatosConsultaAuditoria;
import es.uclm.esi.iso2.servidor.administrador.auditoria.IAuditoriaAccesosService;

/**
 * Controlador del CU35 en el cliente web. Convierte el texto del formulario, llama al contrato del
 * servidor y traduce el resultado o el error a una {@link RespuestaAuditoria} para la vista. No sustituye
 * las validaciones ni los permisos del servidor (D-13).
 */
public class AuditoriaControlador {

    private final IAuditoriaAccesosService servicio;

    public AuditoriaControlador(IAuditoriaAccesosService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /** Accesos a los datos de un paciente. Las fechas vacías o no reconocidas se envían como null (sin límite). */
    public RespuestaAuditoria consultar(String idAdministrador, String idPaciente, String desde, String hasta) {
        try {
            return RespuestaAuditoria.correcta(servicio.consultarAccesos(idAdministrador,
                    new DatosConsultaAuditoria(idPaciente, aFecha(desde), aFecha(hasta))));
        } catch (SecurityException e) {
            return RespuestaAuditoria.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaAuditoria.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaAuditoria.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Fecha en formato AAAA-MM-DD (el de un input type="date"); null si no se reconoce. */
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
}

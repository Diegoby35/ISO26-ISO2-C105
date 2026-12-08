package es.uclm.esi.iso2.cliente.web.administrador.actividad;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administrador.actividad.RespuestaActividad.TipoError;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.actividad.DatosConsultaActividad;
import es.uclm.esi.iso2.servidor.administrador.actividad.IAuditoriaSistemaService;
import es.uclm.esi.iso2.servidor.administrador.actividad.ResultadoActividad;

/**
 * Controlador del CU34 en el cliente web (sub-issue #144). Convierte el texto del formulario de filtros,
 * llama al contrato del servidor y traduce el resultado o el error a una {@link RespuestaActividad} para
 * la vista. No sustituye las validaciones ni los permisos del servidor (D-13).
 */
public class ActividadControlador {

    private final IAuditoriaSistemaService servicio;

    public ActividadControlador(IAuditoriaSistemaService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /**
     * Eventos del sistema que cumplen los filtros. Los filtros vacíos o no reconocidos (una fecha mal
     * escrita, un tipo que no existe) se envían como null, es decir, sin filtrar.
     */
    public RespuestaActividad consultar(String idAdministrador, String idUsuario, String desde, String hasta,
                                       String tipo) {
        return llamar(() -> servicio.consultarEventos(idAdministrador,
                new DatosConsultaActividad(idUsuario, aFecha(desde), aFecha(hasta), aTipo(tipo))));
    }

    /** Traduce las tres excepciones estándar del servidor a un error que la vista sabe mostrar. */
    private static RespuestaActividad llamar(Supplier<ResultadoActividad> llamada) {
        try {
            return RespuestaActividad.correcta(llamada.get());
        } catch (SecurityException e) {
            return RespuestaActividad.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaActividad.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaActividad.error(TipoError.CONFLICTO, e.getMessage());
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

    /** Tipo de evento por su nombre (INICIO_SESION...); null si está vacío o no existe. */
    private static TipoEventoSistema aTipo(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return TipoEventoSistema.valueOf(texto.strip());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}

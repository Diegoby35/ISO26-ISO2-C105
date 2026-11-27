package es.uclm.esi.iso2.cliente.web.medico.seguimiento;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.medico.seguimiento.RespuestaSeguimiento.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.seguimiento.DatosPrescripcion;
import es.uclm.esi.iso2.servidor.medico.seguimiento.IPrescripcionSeguimientoService;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

/**
 * Controlador del CU12 en el cliente web. Depende solo del contrato del servidor: convierte el texto del
 * formulario en los datos del contrato, llama al servicio y traduce el resultado o la excepción a una
 * {@link RespuestaSeguimiento}. Ninguna regla de negocio ni de permisos vive aquí (D-13): un texto que no se
 * entiende se envía como null y lo rechaza el servidor.
 */
public class SeguimientoControlador {

    private final IPrescripcionSeguimientoService servicio;

    public SeguimientoControlador(IPrescripcionSeguimientoService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /** Tipos de prueba para el desplegable del formulario. */
    public List<TipoPrueba> tiposDisponibles() {
        return servicio.consultarCatalogo();
    }

    /** Envía la prescripción al servidor. */
    public RespuestaSeguimiento prescribir(String idMedico, FormularioPrescripcion formulario) {
        if (formulario == null) {
            return RespuestaSeguimiento.error(TipoError.VALIDACION, "No se han recibido los datos del formulario.");
        }
        DatosPrescripcion datos = new DatosPrescripcion(
                formulario.idPaciente(),
                formulario.codigoTipoPrueba(),
                aEnum(MotivoSeguimiento.class, formulario.motivo()),
                formulario.observaciones(),
                aEntero(formulario.intervalo()),
                aEnum(UnidadPeriodicidad.class, formulario.unidad()),
                aEntero(formulario.numeroRevisiones()),
                aFecha(formulario.fechaInicio()));
        return llamar(() -> RespuestaSeguimiento.correcta(servicio.prescribir(idMedico, datos)));
    }

    /** Prescripciones de seguimiento de un paciente. */
    public RespuestaSeguimiento consultar(String idMedico, String idPaciente) {
        return llamar(() -> RespuestaSeguimiento.listado(servicio.consultarPorPaciente(idMedico, idPaciente)));
    }

    /** Traduce siempre igual las tres excepciones estándar del servidor; ninguna llega a la vista. */
    private static RespuestaSeguimiento llamar(Supplier<RespuestaSeguimiento> accion) {
        try {
            return accion.get();
        } catch (SecurityException e) {
            return RespuestaSeguimiento.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaSeguimiento.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaSeguimiento.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Valor del enum con ese nombre (sin distinguir mayúsculas); null si está vacío o no existe. */
    static <E extends Enum<E>> E aEnum(Class<E> tipo, String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(tipo, texto.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Número entero; null si está vacío o no es un número. */
    static Integer aEntero(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(texto.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Fecha en formato ISO (aaaa-mm-dd, el del campo date de HTML); null si está vacía o no es válida. */
    static LocalDate aFecha(String texto) {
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

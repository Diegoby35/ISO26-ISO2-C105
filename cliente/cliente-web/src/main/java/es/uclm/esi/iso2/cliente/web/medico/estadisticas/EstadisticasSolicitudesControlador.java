package es.uclm.esi.iso2.cliente.web.medico.estadisticas;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import es.uclm.esi.iso2.cliente.web.medico.estadisticas.RespuestaEstadisticasSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.estadisticas.DatosFiltroEstadisticas;
import es.uclm.esi.iso2.servidor.medico.estadisticas.IEstadisticasSolicitudesService;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Controlador del CU22 en el cliente web. Solo depende de {@link IEstadisticasSolicitudesService} (D-13):
 * convierte los campos del formulario, pasa los filtros al servidor y traduce sus excepciones a
 * {@link TipoError}. Las reglas (periodo obligatorio, máximo un año, tipo de prueba existente) las comprueba
 * el servidor; el cliente solo rechaza una prioridad que no sea de las tres posibles, porque no puede
 * convertirla.
 */
public class EstadisticasSolicitudesControlador {

    private final IEstadisticasSolicitudesService servicio;

    public EstadisticasSolicitudesControlador(IEstadisticasSolicitudesService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de estadísticas es obligatorio");
    }

    /** Calcula las estadísticas. Las fechas vacías o con un formato no reconocido llegan al servidor como null. */
    public RespuestaEstadisticasSolicitudes consultar(String idMedico, String desde, String hasta,
                                                      String codigoTipoPrueba, String prioridad) {
        Prioridad nivel;
        try {
            nivel = aPrioridad(prioridad);
        } catch (IllegalArgumentException e) {
            return RespuestaEstadisticasSolicitudes.error(TipoError.VALIDACION,
                    "La prioridad debe ser urgente, preferente u ordinaria.");
        }
        try {
            return RespuestaEstadisticasSolicitudes.correcta(servicio.consultarEstadisticas(vacioANull(idMedico),
                    new DatosFiltroEstadisticas(aFecha(desde), aFecha(hasta), vacioANull(codigoTipoPrueba), nivel)));
        } catch (SecurityException e) {
            return RespuestaEstadisticasSolicitudes.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaEstadisticasSolicitudes.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaEstadisticasSolicitudes.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Tipos de prueba del catálogo para el desplegable; si no se pueden leer, el desplegable queda vacío. */
    public List<TipoPrueba> tiposDePrueba() {
        try {
            return List.copyOf(servicio.tiposDePrueba());
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    /** Prioridad del desplegable (URGENTE, PREFERENTE u ORDINARIA); vacía significa todas. */
    private static Prioridad aPrioridad(String texto) {
        String valor = vacioANull(texto);
        return valor == null ? null : Prioridad.valueOf(valor.toUpperCase(Locale.ROOT));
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

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

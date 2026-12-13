package es.uclm.esi.iso2.cliente.web.administrador.estadisticas;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administrador.estadisticas.RespuestaEstadisticasGlobales.TipoError;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.IEstadisticasGlobalesService;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales;

/** Controlador web del CU37: delega la consulta y traduce las excepciones estándar del servidor. */
public final class EstadisticasGlobalesControlador {

    private final IEstadisticasGlobalesService servicio;

    public EstadisticasGlobalesControlador(IEstadisticasGlobalesService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaEstadisticasGlobales consultar(String idAdministrador) {
        return llamar(() -> servicio.consultarEstadisticas(idAdministrador));
    }

    private static RespuestaEstadisticasGlobales llamar(Supplier<ResultadoEstadisticasGlobales> llamada) {
        try {
            return RespuestaEstadisticasGlobales.correcta(llamada.get());
        } catch (SecurityException e) {
            return RespuestaEstadisticasGlobales.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaEstadisticasGlobales.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaEstadisticasGlobales.error(TipoError.CONFLICTO, e.getMessage());
        }
    }
}

package es.uclm.esi.iso2.cliente.web.administracion.seguimiento;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administracion.seguimiento.RespuestaSeguimientoCitas.TipoError;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.IGeneracionCitasSeguimientoService;

/**
 * Controlador del CU13 en el cliente web. Llama a {@link IGeneracionCitasSeguimientoService} y traduce las
 * excepciones estándar a {@link TipoError} (D-13). No genera nada por su cuenta: la generación automática
 * es del servidor.
 */
public class SeguimientoCitasControlador {

    private final IGeneracionCitasSeguimientoService servicio;

    public SeguimientoCitasControlador(IGeneracionCitasSeguimientoService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de generación de citas es obligatorio");
    }

    public RespuestaSeguimientoCitas consultarPendientes(String idAdministrativo) {
        return llamar(() -> RespuestaSeguimientoCitas.conPendientes(
                servicio.consultarPendientes(vacioANull(idAdministrativo))));
    }

    public RespuestaSeguimientoCitas generarAhora(String idAdministrativo) {
        return llamar(() -> RespuestaSeguimientoCitas.conGeneracion(
                servicio.generarAhora(vacioANull(idAdministrativo))));
    }

    private static RespuestaSeguimientoCitas llamar(Supplier<RespuestaSeguimientoCitas> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaSeguimientoCitas.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaSeguimientoCitas.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaSeguimientoCitas.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

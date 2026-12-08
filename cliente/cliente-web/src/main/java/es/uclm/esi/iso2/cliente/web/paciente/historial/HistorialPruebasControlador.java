package es.uclm.esi.iso2.cliente.web.paciente.historial;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.paciente.historial.RespuestaHistorialPruebas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.historial.IHistorialPruebasService;

/**
 * Controlador del CU07 en el cliente web. Solo depende de {@link IHistorialPruebasService} (D-13): pasa los
 * datos al servidor y traduce sus excepciones a {@link TipoError}. No decide qué puede ver el paciente.
 */
public class HistorialPruebasControlador {

    private final IHistorialPruebasService servicio;

    public HistorialPruebasControlador(IHistorialPruebasService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio del historial de pruebas es obligatorio");
    }

    /** Pruebas realizadas del paciente. */
    public RespuestaHistorialPruebas consultarHistorial(String idPaciente) {
        return llamar(() -> RespuestaHistorialPruebas.conHistorial(servicio.consultarHistorial(vacioANull(idPaciente))));
    }

    /** Detalle y resultado de una prueba del paciente. */
    public RespuestaHistorialPruebas consultarPrueba(String idPaciente, String idCita) {
        return llamar(() -> RespuestaHistorialPruebas.conDetalle(
                servicio.consultarPrueba(vacioANull(idPaciente), vacioANull(idCita))));
    }

    private static RespuestaHistorialPruebas llamar(Supplier<RespuestaHistorialPruebas> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaHistorialPruebas.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaHistorialPruebas.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaHistorialPruebas.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

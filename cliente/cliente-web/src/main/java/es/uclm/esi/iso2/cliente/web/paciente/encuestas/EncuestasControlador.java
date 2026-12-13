package es.uclm.esi.iso2.cliente.web.paciente.encuestas;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.paciente.encuestas.RespuestaEncuestas.TipoError;
import es.uclm.esi.iso2.servidor.paciente.encuestas.DatosEncuesta;
import es.uclm.esi.iso2.servidor.paciente.encuestas.IEncuestaSatisfaccionService;

/**
 * Controlador del CU09 en el cliente web. Solo depende de {@link IEncuestaSatisfaccionService} (D-13): convierte el
 * formulario en {@link DatosEncuesta} y traduce las excepciones del servidor a {@link TipoError}. No valida reglas
 * de negocio: una puntuación que no es un número se envía como null para que el servidor diga qué falta.
 */
public class EncuestasControlador {

    private final IEncuestaSatisfaccionService servicio;

    public EncuestasControlador(IEncuestaSatisfaccionService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de encuestas es obligatorio");
    }

    /** Pruebas realizadas del paciente con su encuesta. */
    public RespuestaEncuestas consultarEncuestas(String idPaciente) {
        return llamar(() -> RespuestaEncuestas.conEncuestas(servicio.consultarEncuestas(vacioANull(idPaciente))));
    }

    /** Registra la puntuación y el comentario opcional de una prueba. */
    public RespuestaEncuestas responder(String idPaciente, String idPrueba, String puntuacion, String comentario) {
        DatosEncuesta datos = new DatosEncuesta(vacioANull(idPrueba), numero(puntuacion), vacioANull(comentario));
        return llamar(() -> RespuestaEncuestas.conRespuesta(servicio.responder(vacioANull(idPaciente), datos)));
    }

    private static Integer numero(String texto) {
        String limpio = vacioANull(texto);
        if (limpio == null) {
            return null;
        }
        try {
            return Integer.valueOf(limpio);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static RespuestaEncuestas llamar(Supplier<RespuestaEncuestas> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaEncuestas.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaEncuestas.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaEncuestas.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

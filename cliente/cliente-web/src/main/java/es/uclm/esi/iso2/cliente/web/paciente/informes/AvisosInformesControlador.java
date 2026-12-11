package es.uclm.esi.iso2.cliente.web.paciente.informes;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.paciente.informes.RespuestaAvisosInformes.TipoError;
import es.uclm.esi.iso2.servidor.paciente.informes.IAvisosInformesService;

/**
 * Controlador del CU06 en el cliente web (D-49). Solo depende de {@link IAvisosInformesService} (D-13): pasa los
 * datos al servidor y traduce sus excepciones a {@link TipoError}. Avisar de los informes lo hace el temporizador del
 * sistema, así que aquí no hay ninguna acción para eso.
 */
public class AvisosInformesControlador {

    static final String MARCADO_COMO_LEIDO = "Aviso marcado como leído.";

    private final IAvisosInformesService servicio;

    public AvisosInformesControlador(IAvisosInformesService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de avisos de informes es obligatorio");
    }

    /** Avisos del paciente, el más reciente primero. Solo lee. */
    public RespuestaAvisosInformes consultarAvisos(String idPaciente) {
        return llamar(() -> RespuestaAvisosInformes.correcta(servicio.consultarAvisos(vacioANull(idPaciente))));
    }

    /** Marca un aviso como leído y vuelve a leer los avisos; si falla, trae el error y los avisos. */
    public RespuestaAvisosInformes marcarComoLeido(String idPaciente, String idAviso) {
        String paciente = vacioANull(idPaciente);
        RespuestaAvisosInformes marcado = llamar(() -> {
            servicio.marcarComoLeido(paciente, vacioANull(idAviso));
            return RespuestaAvisosInformes.correcta(servicio.consultarAvisos(paciente), MARCADO_COMO_LEIDO);
        });
        if (marcado.esCorrecta()) {
            return marcado;
        }
        RespuestaAvisosInformes lista = consultarAvisos(paciente);
        return lista.esCorrecta() ? marcado.conAvisos(lista.avisos()) : marcado;
    }

    private static RespuestaAvisosInformes llamar(Supplier<RespuestaAvisosInformes> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaAvisosInformes.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaAvisosInformes.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaAvisosInformes.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

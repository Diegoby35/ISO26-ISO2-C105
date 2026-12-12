package es.uclm.esi.iso2.cliente.web.paciente.incidencias;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.paciente.incidencias.RespuestaIncidenciasPaciente.TipoError;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.DatosIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.IComunicacionIncidenciasService;

/**
 * Controlador del CU08 (paciente) en el cliente web. Solo depende de {@link IComunicacionIncidenciasService} (D-13):
 * convierte el formulario en {@link DatosIncidenciaPaciente} y traduce las excepciones del servidor a
 * {@link TipoError}. No valida reglas de negocio: un tipo que no entiende se envía como null para que el servidor
 * diga qué falta.
 */
public class IncidenciasPacienteControlador {

    private final IComunicacionIncidenciasService servicio;

    public IncidenciasPacienteControlador(IComunicacionIncidenciasService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de comunicación de incidencias es obligatorio");
    }

    /** Citas e incidencias del paciente. */
    public RespuestaIncidenciasPaciente consultar(String idPaciente) {
        return llamar(() -> RespuestaIncidenciasPaciente.conConsulta(
                servicio.consultarIncidencias(vacioANull(idPaciente))));
    }

    /** Comunica una incidencia con lo escrito en el formulario. */
    public RespuestaIncidenciasPaciente comunicar(String idPaciente, FormularioIncidenciaPaciente formulario) {
        DatosIncidenciaPaciente datos = new DatosIncidenciaPaciente(vacioANull(formulario.idCita()),
                tipo(vacioANull(formulario.tipo())), formulario.descripcion(), vacioANull(formulario.claveEnvio()));
        return llamar(() -> RespuestaIncidenciasPaciente.conIncidencia(
                servicio.comunicarIncidencia(vacioANull(idPaciente), datos)));
    }

    private static TipoIncidenciaPaciente tipo(String texto) {
        for (TipoIncidenciaPaciente tipo : TipoIncidenciaPaciente.values()) {
            if (tipo.name().equals(texto)) {
                return tipo;
            }
        }
        return null;
    }

    private static RespuestaIncidenciasPaciente llamar(Supplier<RespuestaIncidenciasPaciente> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaIncidenciasPaciente.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaIncidenciasPaciente.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaIncidenciasPaciente.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

package es.uclm.esi.iso2.cliente.web.administracion.incidencias;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administracion.incidencias.RespuestaIncidenciasAdmision.TipoError;
import es.uclm.esi.iso2.servidor.administracion.incidencias.DatosCierreIncidencia;
import es.uclm.esi.iso2.servidor.administracion.incidencias.IGestionIncidenciasPacienteService;

/**
 * Controlador del CU08 (Admisión) en el cliente web. Solo depende de {@link IGestionIncidenciasPacienteService}
 * (D-13): convierte el formulario en {@link DatosCierreIncidencia} y traduce las excepciones del servidor a
 * {@link TipoError}, sin validar reglas de negocio.
 */
public class IncidenciasAdmisionControlador {

    private final IGestionIncidenciasPacienteService servicio;

    public IncidenciasAdmisionControlador(IGestionIncidenciasPacienteService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de gestión de incidencias es obligatorio");
    }

    /** Incidencias abiertas y cerradas. */
    public RespuestaIncidenciasAdmision consultar(String idAdministrativo) {
        return llamar(() -> RespuestaIncidenciasAdmision.conBandeja(
                servicio.consultarIncidencias(vacioANull(idAdministrativo))));
    }

    /** Cierra una incidencia con la respuesta escrita. */
    public RespuestaIncidenciasAdmision cerrar(String idAdministrativo, FormularioCierre formulario) {
        DatosCierreIncidencia datos = new DatosCierreIncidencia(vacioANull(formulario.idIncidencia()),
                formulario.respuesta());
        return llamar(() -> RespuestaIncidenciasAdmision.conCerrada(
                servicio.cerrarIncidencia(vacioANull(idAdministrativo), datos)));
    }

    private static RespuestaIncidenciasAdmision llamar(Supplier<RespuestaIncidenciasAdmision> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaIncidenciasAdmision.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaIncidenciasAdmision.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaIncidenciasAdmision.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

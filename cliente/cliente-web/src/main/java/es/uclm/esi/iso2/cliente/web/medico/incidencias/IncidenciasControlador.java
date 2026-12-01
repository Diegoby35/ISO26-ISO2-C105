package es.uclm.esi.iso2.cliente.web.medico.incidencias;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.cliente.web.medico.incidencias.RespuestaIncidencias.TipoError;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.medico.incidencias.DatosIncidencia;
import es.uclm.esi.iso2.servidor.medico.incidencias.IRegistroIncidenciasService;

/**
 * Controlador del CU21 en el cliente web. Convierte lo que escribe el médico, llama al contrato del servidor y
 * traduce el resultado o el error a una {@link RespuestaIncidencias} para la vista. No sustituye las
 * validaciones ni los permisos del servidor (D-13, D-35).
 */
public class IncidenciasControlador {

    private final IRegistroIncidenciasService servicio;

    public IncidenciasControlador(IRegistroIncidenciasService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaIncidencias verPrueba(String idMedico, String idCita) {
        return llamar(() -> RespuestaIncidencias.correcta(servicio.consultarPrueba(idMedico, idCita)));
    }

    public RespuestaIncidencias registrar(FormularioIncidencia formulario) {
        DatosIncidencia datos = new DatosIncidencia(formulario.idCita(), aTipo(formulario.tipo()),
                aGravedad(formulario.gravedad()), formulario.descripcion(), formulario.claveEnvio());
        return llamar(() -> RespuestaIncidencias.correcta(servicio.registrarIncidencia(formulario.idMedico(), datos)));
    }

    private static RespuestaIncidencias llamar(Supplier<RespuestaIncidencias> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaIncidencias.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaIncidencias.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaIncidencias.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Tipo por su nombre; si no se reconoce se envía null y es el servidor quien lo rechaza. */
    private static TipoIncidencia aTipo(String texto) {
        if (UtilidadesHttp.estaVacio(texto)) {
            return null;
        }
        try {
            return TipoIncidencia.valueOf(texto.strip());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Gravedad por su nombre; si no se reconoce se envía null y es el servidor quien la rechaza. */
    private static GravedadIncidencia aGravedad(String texto) {
        if (UtilidadesHttp.estaVacio(texto)) {
            return null;
        }
        try {
            return GravedadIncidencia.valueOf(texto.strip());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}

package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaGestionSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.DatosModificacionSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IGestionSolicitudesService;

/**
 * Controlador del CU14 en el cliente web. Convierte el texto que introduce el médico, llama al contrato
 * del servidor y traduce el resultado o el error a una {@link RespuestaGestionSolicitudes} para la vista.
 * No sustituye las validaciones ni los permisos del servidor (D-13): ni siquiera decide qué solicitudes
 * se pueden gestionar, eso lo trae el servidor en cada solicitud.
 */
public class GestionSolicitudesControlador {

    private final IGestionSolicitudesService servicio;

    public GestionSolicitudesControlador(IGestionSolicitudesService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /** Tipos de prueba para el desplegable del formulario de modificación. */
    public List<TipoPrueba> tiposDisponibles() {
        return servicio.consultarCatalogo();
    }

    public RespuestaGestionSolicitudes misSolicitudes(String idMedico) {
        return llamar(() -> RespuestaGestionSolicitudes.correcta(servicio.consultarSolicitudes(idMedico)));
    }

    public RespuestaGestionSolicitudes verSolicitud(String idMedico, String idSolicitud) {
        return llamar(() -> RespuestaGestionSolicitudes.correcta(servicio.consultarSolicitud(idMedico, idSolicitud)));
    }

    public RespuestaGestionSolicitudes modificar(String idMedico, FormularioModificacion formulario) {
        if (formulario == null) {
            return RespuestaGestionSolicitudes.error(TipoError.VALIDACION,
                    "No se han recibido los datos del formulario.");
        }
        DatosModificacionSolicitud datos = new DatosModificacionSolicitud(formulario.idSolicitud(),
                formulario.codigoTipoPrueba(), formulario.indicacionClinica(), formulario.justificacion(),
                SolicitudPruebaControlador.aPrioridad(formulario.prioridad()));
        return llamar(() -> RespuestaGestionSolicitudes.correcta(servicio.modificarSolicitud(idMedico, datos)));
    }

    public RespuestaGestionSolicitudes eliminar(String idMedico, String idSolicitud) {
        return llamar(() -> RespuestaGestionSolicitudes.correcta(servicio.eliminarSolicitud(idMedico, idSolicitud)));
    }

    /** Ninguna excepción del servidor llega a la vista: se traduce a su tipo de error. */
    private static RespuestaGestionSolicitudes llamar(Supplier<RespuestaGestionSolicitudes> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaGestionSolicitudes.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaGestionSolicitudes.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaGestionSolicitudes.error(TipoError.CONFLICTO, e.getMessage());
        }
    }
}

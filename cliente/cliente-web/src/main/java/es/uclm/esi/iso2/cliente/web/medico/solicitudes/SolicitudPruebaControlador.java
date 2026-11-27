package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaSolicitud.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.DatosSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ISolicitudPruebasService;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Controlador del CU11 en el cliente web. Recoge lo que introduce el médico, llama al contrato
 * del servidor y traduce el resultado o el error a una {@link RespuestaSolicitud} para la vista.
 * No sustituye las validaciones ni los permisos del servidor (D-13).
 */
public class SolicitudPruebaControlador {

    private final ISolicitudPruebasService servicio;

    public SolicitudPruebaControlador(ISolicitudPruebasService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /** Tipos de prueba para el desplegable del formulario. */
    public List<TipoPrueba> tiposDisponibles() {
        return servicio.consultarCatalogo();
    }

    public RespuestaSolicitud enviar(String idMedico, FormularioSolicitud formulario) {
        if (formulario == null) {
            return RespuestaSolicitud.error(TipoError.VALIDACION, "No se han recibido los datos del formulario.");
        }
        DatosSolicitud datos = new DatosSolicitud(
                formulario.idPaciente(),
                formulario.codigoTipoPrueba(),
                formulario.indicacionClinica(),
                formulario.justificacion(),
                aPrioridad(formulario.prioridad()));
        try {
            return RespuestaSolicitud.correcta(servicio.solicitarPrueba(idMedico, datos));
        } catch (SecurityException e) {
            return RespuestaSolicitud.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaSolicitud.error(TipoError.VALIDACION, e.getMessage());
        }
    }

    /**
     * Convierte el texto del formulario en la prioridad. Si no se reconoce se envía null y es el
     * servidor quien la rechaza como obligatoria, para que la regla viva en un único sitio. La reutiliza
     * el formulario de modificación del CU14.
     */
    static Prioridad aPrioridad(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Prioridad.valueOf(texto.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}

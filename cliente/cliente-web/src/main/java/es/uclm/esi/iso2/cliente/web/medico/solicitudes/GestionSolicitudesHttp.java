package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU14. {@code AplicacionClienteWeb} registra esta ruta junto a las de
 * los demás casos de uso (D-17). Tiene su propia raíz, {@code /mis-solicitudes}, distinta de la del CU11
 * ({@code /solicitudes}), para que ninguna ruta de un caso de uso cuelgue de la del otro.
 */
public final class GestionSolicitudesHttp {

    public static final String RUTA_MIS_SOLICITUDES = "/mis-solicitudes";
    public static final String RUTA_MODIFICAR = RUTA_MIS_SOLICITUDES + "/modificar";
    public static final String RUTA_ELIMINAR = RUTA_MIS_SOLICITUDES + "/eliminar";

    private GestionSolicitudesHttp() {
    }

    /**
     * GET sin médico pide el identificador; GET con médico muestra sus solicitudes; GET a /modificar o
     * /eliminar muestra el formulario o la confirmación de esa solicitud; POST a /modificar o /eliminar
     * aplica el cambio y vuelve a la lista actualizada (o al formulario, con lo escrito, si hay error).
     */
    public static void atender(HttpExchange intercambio, GestionSolicitudesControlador controlador)
            throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idMedico = campos.get("idMedico");
        String idSolicitud = campos.get("idSolicitud");
        String html;
        if (post && RUTA_MODIFICAR.equals(ruta)) {
            FormularioModificacion formulario = new FormularioModificacion(idSolicitud,
                    campos.get("codigoTipoPrueba"), campos.get("indicacionClinica"), campos.get("justificacion"),
                    campos.get("prioridad"));
            RespuestaGestionSolicitudes respuesta = controlador.modificar(idMedico, formulario);
            html = respuesta.esCorrecta()
                    ? VistaGestionSolicitudesHtml.listado(idMedico, controlador.misSolicitudes(idMedico),
                            "Solicitud " + respuesta.solicitud().idSolicitud() + " modificada.")
                    : VistaGestionSolicitudesHtml.formularioModificacion(idMedico, controlador.tiposDisponibles(),
                            formulario, respuesta);
        } else if (post && RUTA_ELIMINAR.equals(ruta)) {
            RespuestaGestionSolicitudes respuesta = controlador.eliminar(idMedico, idSolicitud);
            html = respuesta.esCorrecta()
                    ? VistaGestionSolicitudesHtml.listado(idMedico, controlador.misSolicitudes(idMedico),
                            "Solicitud " + respuesta.solicitud().idSolicitud()
                                    + " eliminada: queda CANCELADA y se conserva en el historial.")
                    : VistaGestionSolicitudesHtml.error(idMedico, respuesta);
        } else if (estaVacio(idMedico)) {
            html = VistaGestionSolicitudesHtml.identificacion(idMedico);
        } else if (RUTA_MODIFICAR.equals(ruta)) {
            html = VistaGestionSolicitudesHtml.modificar(idMedico, controlador.tiposDisponibles(),
                    controlador.verSolicitud(idMedico, idSolicitud));
        } else if (RUTA_ELIMINAR.equals(ruta)) {
            html = VistaGestionSolicitudesHtml.confirmarEliminacion(idMedico,
                    controlador.verSolicitud(idMedico, idSolicitud));
        } else {
            html = VistaGestionSolicitudesHtml.listado(idMedico, controlador.misSolicitudes(idMedico), null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

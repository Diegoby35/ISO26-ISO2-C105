package es.uclm.esi.iso2.cliente.web.administrador.integraciones;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.administrador.integraciones.EstadoIntegracion;

/**
 * Atiende las peticiones HTTP del CU36. {@code AplicacionClienteWeb} registra esta ruta junto a las de los demás
 * casos de uso (D-17). Las acciones que cambian algo (guardar una conexión, comprobar las conexiones) solo se
 * hacen por POST.
 */
public final class IntegracionesHttp {

    public static final String RUTA_INTEGRACIONES = "/integraciones";
    public static final String RUTA_GUARDAR_CONEXION = RUTA_INTEGRACIONES + "/conexion";
    public static final String RUTA_COMPROBAR = RUTA_INTEGRACIONES + "/comprobar";

    private IntegracionesHttp() {
    }

    /**
     * GET sin administrador muestra el acceso; GET con administrador muestra el estado de los sistemas (y, con
     * {@code sistema}, el formulario relleno con esa conexión). POST a /conexion guarda y POST a /comprobar
     * comprueba; si el servidor rechaza la conexión, vuelve con el error y con lo que el administrador había
     * escrito.
     */
    public static void atender(HttpExchange intercambio, IntegracionesControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdministrador = campos.get("idAdministrador");
        String html;
        if (post && RUTA_GUARDAR_CONEXION.equals(ruta)) {
            FormularioConexion formulario = FormularioConexion.desdeCampos(campos);
            RespuestaIntegraciones respuesta = controlador.guardarConexion(idAdministrador, formulario);
            html = respuesta.esCorrecta()
                    ? VistaIntegracionesHtml.panel(idAdministrador, respuesta, null, null)
                    : VistaIntegracionesHtml.panel(idAdministrador, controlador.consultar(idAdministrador), respuesta,
                            formulario);
        } else if (post && RUTA_COMPROBAR.equals(ruta)) {
            html = VistaIntegracionesHtml.panel(idAdministrador, controlador.comprobar(idAdministrador), null, null);
        } else if (estaVacio(idAdministrador)) {
            html = VistaIntegracionesHtml.acceso(idAdministrador);
        } else {
            RespuestaIntegraciones situacion = controlador.consultar(idAdministrador);
            html = VistaIntegracionesHtml.panel(idAdministrador, situacion, null,
                    conexionAModificar(situacion, campos.get("sistema")));
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    /** Formulario con la conexión del sistema indicado (o uno nuevo, si aún no tiene); null si no se indica. */
    private static FormularioConexion conexionAModificar(RespuestaIntegraciones situacion, String sistema) {
        if (!situacion.esCorrecta() || estaVacio(sistema)) {
            return null;
        }
        return situacion.resultado().sistemas().stream()
                .filter(s -> s.sistema().name().equals(sistema.strip()))
                .findFirst()
                .map(IntegracionesHttp::formulario)
                .orElse(null);
    }

    private static FormularioConexion formulario(EstadoIntegracion estado) {
        return estado.conexion() == null
                ? FormularioConexion.nuevo(estado.sistema().name())
                : FormularioConexion.desdeConexion(estado.conexion());
    }
}

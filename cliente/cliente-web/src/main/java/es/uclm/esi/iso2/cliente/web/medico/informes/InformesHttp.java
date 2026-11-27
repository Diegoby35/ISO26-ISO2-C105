package es.uclm.esi.iso2.cliente.web.medico.informes;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.informe.Informe;

/**
 * Atiende las peticiones HTTP del CU18. GET abre una prueba (o muestra el formulario para indicarla). POST a
 * /guardar guarda el borrador y, si el médico pulsó "Firmar", pide confirmación antes de firmar, porque firmar
 * no se puede deshacer (RFD-06). POST a /firmar firma el borrador y POST a /nueva-version crea una nueva
 * versión de un informe firmado.
 */
public final class InformesHttp {

    public static final String RUTA_INFORMES = "/informes";
    public static final String RUTA_GUARDAR = RUTA_INFORMES + "/guardar";
    public static final String RUTA_FIRMAR = RUTA_INFORMES + "/firmar";
    public static final String RUTA_NUEVA_VERSION = RUTA_INFORMES + "/nueva-version";

    /** Valor del botón que pide firmar después de guardar el borrador. */
    static final String ACCION_FIRMAR = "firmar";
    static final String AVISO_BORRADOR = "Borrador guardado";
    static final String AVISO_BORRADOR_CREADO = "Borrador creado";

    private InformesHttp() {
    }

    public static void atender(HttpExchange intercambio, InformesControlador controlador) throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        FormularioInforme formulario = FormularioInforme.desdeCampos(campos);
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        String html;
        if (post && RUTA_GUARDAR.equals(ruta)) {
            html = guardar(formulario, ACCION_FIRMAR.equals(campos.get("accion")), controlador);
        } else if (post && RUTA_FIRMAR.equals(ruta)) {
            html = tras(formulario, controlador.firmar(formulario.idMedico(), formulario.idCita()), "Informe firmado",
                    controlador);
        } else if (post && RUTA_NUEVA_VERSION.equals(ruta)) {
            html = tras(formulario, controlador.nuevaVersion(formulario.idMedico(), formulario.idCita()),
                    "Nueva versión creada en borrador", controlador);
        } else if (estaVacio(formulario.idMedico()) || estaVacio(formulario.idCita())) {
            html = VistaInformesHtml.abrirPrueba(formulario.idMedico(), formulario.idCita());
        } else {
            html = VistaInformesHtml.detalle(soloPrueba(formulario),
                    controlador.verPrueba(formulario.idMedico(), formulario.idCita()), null, null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    /** Guarda el borrador; si se pidió firmar y se ha guardado, muestra la confirmación de la firma. */
    private static String guardar(FormularioInforme formulario, boolean firmar, InformesControlador controlador) {
        RespuestaInforme respuesta = controlador.guardarBorrador(formulario);
        if (!respuesta.esCorrecta()) {
            return conError(formulario, respuesta, controlador);
        }
        if (firmar) {
            return VistaInformesHtml.confirmarFirma(formulario.idMedico(), respuesta);
        }
        String aviso = respuesta.resultado().versionCreada()
                ? AVISO_BORRADOR_CREADO + " (versión " + respuesta.resultado().actual().version() + ")"
                : AVISO_BORRADOR;
        return VistaInformesHtml.detalle(soloPrueba(formulario), respuesta, aviso, null);
    }

    /** Tras firmar o crear una versión: la prueba con un aviso que dice la versión, o con el error. */
    private static String tras(FormularioInforme formulario, RespuestaInforme respuesta, String aviso,
                               InformesControlador controlador) {
        if (!respuesta.esCorrecta()) {
            return conError(soloPrueba(formulario), respuesta, controlador);
        }
        Informe actual = respuesta.resultado().actual();
        return VistaInformesHtml.detalle(soloPrueba(formulario), respuesta,
                aviso + " (versión " + actual.version() + ")", null);
    }

    /**
     * Vuelve a la prueba con el error y con lo que había escrito el médico; si ni siquiera se puede abrir la
     * prueba, muestra solo el error.
     */
    private static String conError(FormularioInforme formulario, RespuestaInforme error,
                                   InformesControlador controlador) {
        RespuestaInforme prueba = controlador.verPrueba(formulario.idMedico(), formulario.idCita());
        return prueba.esCorrecta()
                ? VistaInformesHtml.detalle(formulario, prueba, null, error)
                : VistaInformesHtml.detalle(formulario, error, null, null);
    }

    private static FormularioInforme soloPrueba(FormularioInforme formulario) {
        return FormularioInforme.soloPrueba(formulario.idMedico(), formulario.idCita());
    }
}

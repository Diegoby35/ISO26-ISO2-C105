package es.uclm.esi.iso2.cliente.web.medico.incidencias;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU21: GET abre una prueba (o muestra el formulario para indicarla) y POST a
 * /registrar guarda la incidencia. Si se guarda, redirige a la prueba (POST-redirect-GET, 303) para que recargar
 * la página no vuelva a enviarla (D-35).
 */
public final class IncidenciasHttp {

    public static final String RUTA_INCIDENCIAS = "/incidencias";
    public static final String RUTA_REGISTRAR = RUTA_INCIDENCIAS + "/registrar";
    static final String AVISO_REGISTRADA = "Incidencia registrada correctamente";
    static final String CAMPO_REGISTRADA = "registrada";

    private IncidenciasHttp() {
    }

    public static void atender(HttpExchange intercambio, IncidenciasControlador controlador) throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        FormularioIncidencia formulario = FormularioIncidencia.desdeCampos(campos);
        if (UtilidadesHttp.esPost(intercambio) && RUTA_REGISTRAR.equals(intercambio.getRequestURI().getPath())) {
            registrar(intercambio, formulario, controlador);
            return;
        }
        String html;
        if (estaVacio(formulario.idMedico()) || estaVacio(formulario.idCita())) {
            html = VistaIncidenciasHtml.abrirPrueba(formulario.idMedico(), formulario.idCita());
        } else {
            String aviso = estaVacio(campos.get(CAMPO_REGISTRADA)) ? null : AVISO_REGISTRADA;
            html = VistaIncidenciasHtml.detalle(FormularioIncidencia.soloPrueba(formulario.idMedico(), formulario.idCita()),
                    controlador.verPrueba(formulario.idMedico(), formulario.idCita()), aviso, null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    /**
     * Si se registra, redirige a la prueba con el aviso. Si falla, vuelve a la prueba con el error y con lo que
     * había escrito el médico; si ni siquiera se puede abrir la prueba, muestra solo el error.
     */
    private static void registrar(HttpExchange intercambio, FormularioIncidencia formulario,
                                  IncidenciasControlador controlador) throws IOException {
        RespuestaIncidencias respuesta = controlador.registrar(formulario);
        if (respuesta.esCorrecta()) {
            redirigir(intercambio, ruta(formulario.idMedico(), respuesta.resultado().idCita()) + "&" + CAMPO_REGISTRADA + "=si");
            return;
        }
        RespuestaIncidencias prueba = controlador.verPrueba(formulario.idMedico(), formulario.idCita());
        String html = prueba.esCorrecta()
                ? VistaIncidenciasHtml.detalle(formulario, prueba, null, respuesta)
                : VistaIncidenciasHtml.detalle(formulario, respuesta, null, null);
        UtilidadesHttp.responder(intercambio, html);
    }

    /** Ruta de una prueba para una cabecera Location (sin escapar como HTML). */
    static String ruta(String idMedico, String idCita) {
        return RUTA_INCIDENCIAS + "?idMedico=" + codificar(idMedico) + "&idCita=" + codificar(idCita);
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto == null ? "" : texto, StandardCharsets.UTF_8);
    }

    private static void redirigir(HttpExchange intercambio, String destino) throws IOException {
        intercambio.getResponseHeaders().set("Location", destino);
        intercambio.sendResponseHeaders(303, -1);
        intercambio.close();
    }
}

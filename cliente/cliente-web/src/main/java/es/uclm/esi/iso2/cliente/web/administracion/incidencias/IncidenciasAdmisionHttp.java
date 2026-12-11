package es.uclm.esi.iso2.cliente.web.administracion.incidencias;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU08 - Comunicar incidencias (Admisión).
 *
 * <ul>
 *   <li>{@code GET /incidencias-admision}: acceso, o, si llega el administrativo, las incidencias abiertas (cada una
 *       con su formulario para cerrarla) y las cerradas.</li>
 *   <li>{@code POST /incidencias-admision/cerrar}: cierra la incidencia y redirige (303) a la bandeja con el aviso,
 *       así que recargar no la vuelve a enviar. Si hay un error, vuelve a la bandeja con el error y la respuesta
 *       escrita. Un {@code GET} a esta ruta no cierra nada.</li>
 * </ul>
 */
public final class IncidenciasAdmisionHttp {

    public static final String RUTA_INCIDENCIAS_ADMISION = "/incidencias-admision";
    public static final String RUTA_CERRAR = RUTA_INCIDENCIAS_ADMISION + "/cerrar";
    static final String CAMPO_CERRADA = "cerrada";
    static final String AVISO_CERRADA = "Incidencia cerrada. El paciente ya puede ver su respuesta.";

    private IncidenciasAdmisionHttp() {
    }

    public static void atender(HttpExchange intercambio, IncidenciasAdmisionControlador controlador)
            throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdministrativo = campos.get("idAdministrativo");
        if (estaVacio(idAdministrativo)) {
            UtilidadesHttp.responder(intercambio, VistaIncidenciasAdmisionHtml.acceso());
            return;
        }
        String usuario = idAdministrativo.strip();
        if (UtilidadesHttp.esPost(intercambio) && RUTA_CERRAR.equals(intercambio.getRequestURI().getPath())) {
            FormularioCierre formulario = FormularioCierre.desde(campos);
            RespuestaIncidenciasAdmision respuesta = controlador.cerrar(usuario, formulario);
            if (respuesta.esCorrecta()) {
                intercambio.getResponseHeaders().set("Location", ruta(usuario) + "&" + CAMPO_CERRADA + "=si");
                intercambio.sendResponseHeaders(303, -1);
                intercambio.close();
                return;
            }
            UtilidadesHttp.responder(intercambio, VistaIncidenciasAdmisionHtml.bandeja(usuario,
                    controlador.consultar(usuario), formulario, null, respuesta));
            return;
        }
        String aviso = estaVacio(campos.get(CAMPO_CERRADA)) ? null : AVISO_CERRADA;
        UtilidadesHttp.responder(intercambio, VistaIncidenciasAdmisionHtml.bandeja(usuario,
                controlador.consultar(usuario), FormularioCierre.VACIO, aviso, null));
    }

    /** Ruta de la bandeja para una cabecera Location (sin escapar como HTML). */
    static String ruta(String idAdministrativo) {
        return RUTA_INCIDENCIAS_ADMISION + "?idAdministrativo="
                + URLEncoder.encode(idAdministrativo, StandardCharsets.UTF_8);
    }
}

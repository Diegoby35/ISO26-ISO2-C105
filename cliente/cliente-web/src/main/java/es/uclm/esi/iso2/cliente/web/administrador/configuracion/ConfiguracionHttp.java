package es.uclm.esi.iso2.cliente.web.administrador.configuracion;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU32. {@code AplicacionClienteWeb} registra esta ruta junto a las de los
 * demás casos de uso (D-17). Las acciones que cambian la configuración solo se hacen por POST.
 */
public final class ConfiguracionHttp {

    public static final String RUTA_CONFIGURACION = "/configuracion";
    public static final String RUTA_GUARDAR_TIPO = RUTA_CONFIGURACION + "/tipo-prueba";
    public static final String RUTA_GUARDAR_HORARIO = RUTA_CONFIGURACION + "/horario";

    private ConfiguracionHttp() {
    }

    /**
     * GET sin administrador muestra el acceso; GET con administrador muestra la configuración (y, con
     * {@code codigo}, el formulario relleno para modificar ese tipo). POST a /tipo-prueba o /horario guarda
     * y vuelve a mostrar la configuración; si el servidor lo rechaza, vuelve con el error y con lo que el
     * administrador había escrito.
     */
    public static void atender(HttpExchange intercambio, ConfiguracionControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdministrador = campos.get("idAdministrador");
        String html;
        if (post && RUTA_GUARDAR_TIPO.equals(ruta)) {
            FormularioTipoPrueba formulario = FormularioTipoPrueba.desdeCampos(campos);
            RespuestaConfiguracion respuesta = controlador.guardarTipoPrueba(idAdministrador, formulario);
            html = respuesta.esCorrecta()
                    ? VistaConfiguracionHtml.panel(idAdministrador, respuesta, null, null, null)
                    : VistaConfiguracionHtml.panel(idAdministrador, controlador.consultar(idAdministrador), respuesta,
                            formulario, null);
        } else if (post && RUTA_GUARDAR_HORARIO.equals(ruta)) {
            FormularioHorario formulario = FormularioHorario.desdeCampos(campos);
            RespuestaConfiguracion respuesta = controlador.guardarHorario(idAdministrador, formulario);
            html = respuesta.esCorrecta()
                    ? VistaConfiguracionHtml.panel(idAdministrador, respuesta, null, null, null)
                    : VistaConfiguracionHtml.panel(idAdministrador, controlador.consultar(idAdministrador), respuesta,
                            null, formulario);
        } else if (estaVacio(idAdministrador)) {
            html = VistaConfiguracionHtml.acceso(idAdministrador);
        } else {
            RespuestaConfiguracion configuracion = controlador.consultar(idAdministrador);
            html = VistaConfiguracionHtml.panel(idAdministrador, configuracion, null,
                    tipoAModificar(configuracion, campos.get("codigo")), null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    /** Formulario relleno con el tipo que se quiere modificar, si existe en la configuración devuelta. */
    private static FormularioTipoPrueba tipoAModificar(RespuestaConfiguracion configuracion, String codigo) {
        if (!configuracion.esCorrecta() || estaVacio(codigo)) {
            return null;
        }
        return configuracion.resultado().tiposPrueba().stream()
                .filter(tipo -> tipo.codigo().equals(codigo.strip()))
                .findFirst()
                .map(FormularioTipoPrueba::desdeTipo)
                .orElse(null);
    }
}

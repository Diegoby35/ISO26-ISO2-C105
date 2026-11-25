package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoPaciente;

/**
 * Atiende las peticiones HTTP del CU23. {@code AplicacionClienteWeb} registra esta ruta junto a las de los
 * demás casos de uso (D-17). Dar de alta y modificar solo se hace por POST.
 */
public final class PacientesHttp {

    public static final String RUTA_PACIENTES = "/pacientes";
    public static final String RUTA_ALTA = RUTA_PACIENTES + "/alta";
    public static final String RUTA_FICHA = RUTA_PACIENTES + "/ficha";

    private PacientesHttp() {
    }

    /**
     * GET sin administrativo muestra el acceso; con él, el listado. GET a /alta muestra el formulario vacío y
     * a /ficha el de un paciente; POST a esas rutas guarda y muestra la ficha resultante. Si el servidor lo
     * rechaza, se vuelve al formulario con el error y con lo que había escrito el administrativo.
     */
    public static void atender(HttpExchange intercambio, PacientesControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdministrativo = campos.get("idAdministrativo");
        String html;
        if (RUTA_ALTA.equals(ruta)) {
            html = post
                    ? alta(controlador, idAdministrativo, FormularioPaciente.desdeCampos(campos))
                    : VistaPacientesHtml.alta(idAdministrativo, FormularioPaciente.vacio(), null);
        } else if (RUTA_FICHA.equals(ruta)) {
            String idPaciente = campos.get("idPaciente");
            html = post
                    ? modificacion(controlador, idAdministrativo, idPaciente, FormularioPaciente.desdeCampos(campos))
                    : VistaPacientesHtml.ficha(idAdministrativo, controlador.consultar(idAdministrativo, idPaciente));
        } else if (estaVacio(idAdministrativo)) {
            html = VistaPacientesHtml.acceso();
        } else {
            String filtro = campos.get("filtro");
            html = VistaPacientesHtml.listado(idAdministrativo, filtro, controlador.listar(idAdministrativo, filtro));
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    private static String alta(PacientesControlador controlador, String idAdministrativo, FormularioPaciente formulario) {
        RespuestaPacientes<ResultadoPaciente> respuesta = controlador.darDeAlta(idAdministrativo, formulario);
        return respuesta.esCorrecta()
                ? VistaPacientesHtml.ficha(idAdministrativo, respuesta)
                : VistaPacientesHtml.alta(idAdministrativo, formulario, respuesta);
    }

    private static String modificacion(PacientesControlador controlador, String idAdministrativo, String idPaciente,
                                       FormularioPaciente formulario) {
        RespuestaPacientes<ResultadoPaciente> respuesta = controlador.modificar(idAdministrativo, idPaciente, formulario);
        return respuesta.esCorrecta()
                ? VistaPacientesHtml.ficha(idAdministrativo, respuesta)
                : VistaPacientesHtml.modificacionRechazada(idAdministrativo, idPaciente, formulario, respuesta);
    }
}

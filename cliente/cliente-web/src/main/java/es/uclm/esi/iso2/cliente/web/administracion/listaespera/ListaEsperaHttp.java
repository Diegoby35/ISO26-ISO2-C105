package es.uclm.esi.iso2.cliente.web.administracion.listaespera;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU28 - Gestión de la lista de espera.
 */
public final class ListaEsperaHttp {

    public static final String RUTA_LISTA_ESPERA = "/lista-espera";
    public static final String RUTA_ALTA = RUTA_LISTA_ESPERA + "/alta";
    public static final String RUTA_RETIRAR = RUTA_LISTA_ESPERA + "/retirar";
    public static final String RUTA_PRIORIDAD = RUTA_LISTA_ESPERA + "/prioridad";

    private ListaEsperaHttp() {
    }

    public static void atender(HttpExchange intercambio, ListaEsperaControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        boolean post = UtilidadesHttp.esPost(intercambio);
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdmin = campos.get("idAdministrativo");
        String html;

        if (RUTA_ALTA.equals(ruta)) {
            html = post
                    ? anadir(controlador, idAdmin, FormularioListaEspera.desdeCampos(campos))
                    : VistaListaEsperaHtml.alta(idAdmin, FormularioListaEspera.vacio(), null);
        } else if (RUTA_RETIRAR.equals(ruta) && post) {
            html = retirar(controlador, idAdmin, campos.get("idEntrada"));
        } else if (RUTA_PRIORIDAD.equals(ruta) && post) {
            html = modificarPrioridad(controlador, idAdmin,
                    campos.get("idEntrada"), campos.get("prioridad"), campos.get("motivo"));
        } else if (estaVacio(idAdmin)) {
            html = VistaListaEsperaHtml.acceso();
        } else {
            html = consultar(controlador, idAdmin, campos, null, null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    private static String consultar(ListaEsperaControlador controlador, String idAdmin,
                                    Map<String, String> campos, String aviso, RespuestaListaEspera errorAccion) {
        String idPaciente = campos.get("idPaciente");
        String codigoPrueba = campos.get("codigoTipoPrueba");
        String prioridad = campos.get("prioridad");
        RespuestaListaEspera lista = controlador.consultar(idAdmin, idPaciente, codigoPrueba, prioridad);
        return VistaListaEsperaHtml.listado(idAdmin, idPaciente, codigoPrueba, prioridad, lista, aviso, errorAccion);
    }

    private static String anadir(ListaEsperaControlador controlador, String idAdmin, FormularioListaEspera form) {
        RespuestaListaEspera respuesta = controlador.anadir(idAdmin, form);
        if (respuesta.esCorrecta()) {
            RespuestaListaEspera lista = controlador.consultar(idAdmin, null, null, null);
            String aviso = respuesta.entrada().aviso() + " (" + respuesta.entrada().idEntrada() + ")";
            return VistaListaEsperaHtml.listado(idAdmin, null, null, null, lista, aviso, null);
        }
        return VistaListaEsperaHtml.alta(idAdmin, form, respuesta);
    }

    private static String retirar(ListaEsperaControlador controlador, String idAdmin, String idEntrada) {
        return responderSobreListado(controlador, idAdmin, controlador.retirar(idAdmin, idEntrada));
    }

    private static String modificarPrioridad(ListaEsperaControlador controlador, String idAdmin,
                                             String idEntrada, String prioridad, String motivo) {
        return responderSobreListado(controlador, idAdmin,
                controlador.modificarPrioridad(idAdmin, idEntrada, prioridad, motivo));
    }

    private static String responderSobreListado(ListaEsperaControlador controlador, String idAdmin,
                                                RespuestaListaEspera respuesta) {
        RespuestaListaEspera lista = controlador.consultar(idAdmin, null, null, null);
        if (respuesta.esCorrecta()) {
            return VistaListaEsperaHtml.listado(idAdmin, null, null, null, lista, respuesta.entrada().aviso(), null);
        }
        return VistaListaEsperaHtml.listado(idAdmin, null, null, null, lista, null, respuesta);
    }
}

package es.uclm.esi.iso2.cliente.web.medico.consultainformes;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Rutas del CU19 (solo lectura, todas por GET): la búsqueda de informes, un informe abierto y sus imágenes.
 */
public final class ConsultaInformesHttp {

    public static final String RUTA_CONSULTA_INFORMES = "/consulta-informes";
    public static final String RUTA_INFORME = RUTA_CONSULTA_INFORMES + "/informe";
    public static final String RUTA_IMAGENES = RUTA_CONSULTA_INFORMES + "/imagenes";

    private ConsultaInformesHttp() {
    }

    public static void atender(HttpExchange intercambio, ConsultaInformesControlador controlador) throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String ruta = intercambio.getRequestURI().getPath();
        String idMedico = campos.get("idMedico");
        String idCita = campos.get("idCita");
        String html;
        if (RUTA_INFORME.equals(ruta) && !estaVacio(idCita)) {
            html = VistaConsultaInformesHtml.informe(idMedico, controlador.abrirInforme(idMedico, idCita));
        } else if (RUTA_IMAGENES.equals(ruta) && !estaVacio(idCita)) {
            html = VistaConsultaInformesHtml.imagenes(idMedico, controlador.verImagenes(idMedico, idCita));
        } else {
            FormularioBusqueda formulario = FormularioBusqueda.desdeCampos(campos);
            html = VistaConsultaInformesHtml.busqueda(formulario, controlador.tiposDePrueba(),
                    estaVacio(idMedico) ? null : controlador.buscar(formulario));
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

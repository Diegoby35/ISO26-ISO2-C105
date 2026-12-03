package es.uclm.esi.iso2.cliente.web.medico.seguimiento;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU12. {@code AplicacionClienteWeb} registra esta ruta junto a las de los
 * demás casos de uso (D-17).
 */
public final class SeguimientoHttp {

    public static final String RUTA_SEGUIMIENTO = "/seguimiento";

    private SeguimientoHttp() {
    }

    /**
     * GET muestra el formulario y, si se indica un paciente, sus prescripciones. POST registra la prescripción
     * y muestra la confirmación, o vuelve al formulario con el error y lo que había escrito el médico.
     */
    public static void atender(HttpExchange intercambio, SeguimientoControlador controlador) throws IOException {
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idMedico = campos.get("idMedico");
        String html;
        if (UtilidadesHttp.esPost(intercambio)) {
            FormularioPrescripcion formulario = new FormularioPrescripcion(campos.get("idPaciente"),
                    campos.get("codigoTipoPrueba"), campos.get("motivo"), campos.get("observaciones"),
                    campos.get("intervalo"), campos.get("unidad"), campos.get("numeroRevisiones"),
                    campos.get("fechaInicio"));
            RespuestaSeguimiento respuesta = controlador.prescribir(idMedico, formulario);
            html = respuesta.esCorrecta()
                    ? VistaSeguimientoHtml.confirmacion(respuesta.resultado(), idMedico)
                    : VistaSeguimientoHtml.pagina(controlador.tiposDisponibles(), idMedico, formulario, respuesta, null);
        } else {
            String idPaciente = campos.get("idPaciente");
            RespuestaSeguimiento listado = UtilidadesHttp.estaVacio(idPaciente)
                    ? null : controlador.consultar(idMedico, idPaciente);
            html = VistaSeguimientoHtml.pagina(controlador.tiposDisponibles(), idMedico,
                    FormularioPrescripcion.paraPaciente(idPaciente), null, listado);
        }
        UtilidadesHttp.responder(intercambio, html);
    }
}

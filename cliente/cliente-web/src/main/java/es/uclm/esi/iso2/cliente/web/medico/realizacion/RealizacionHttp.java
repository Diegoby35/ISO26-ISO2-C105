package es.uclm.esi.iso2.cliente.web.medico.realizacion;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU20: GET abre una cita (o muestra el formulario para indicarla) y POST a
 * /registrar guarda la realización y vuelve a mostrar la cita con su nuevo estado.
 */
public final class RealizacionHttp {

    public static final String RUTA_REALIZACION = "/realizacion";
    public static final String RUTA_REGISTRAR = RUTA_REALIZACION + "/registrar";

    static final String AVISO_REGISTRADA = "Realización registrada correctamente";

    private RealizacionHttp() {
    }

    public static void atender(HttpExchange intercambio, RealizacionControlador controlador) throws IOException {
        FormularioRealizacion formulario = FormularioRealizacion.desdeCampos(UtilidadesHttp.leerCampos(intercambio));
        String html;
        if (UtilidadesHttp.esPost(intercambio) && RUTA_REGISTRAR.equals(intercambio.getRequestURI().getPath())) {
            html = registrar(formulario, controlador);
        } else if (estaVacio(formulario.idMedico()) || estaVacio(formulario.idCita())) {
            html = VistaRealizacionHtml.abrirCita(formulario.idMedico(), formulario.idCita());
        } else {
            html = VistaRealizacionHtml.detalle(formulario,
                    controlador.verCita(formulario.idMedico(), formulario.idCita()), null, null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    /**
     * Si se registra, muestra la cita realizada con un aviso. Si falla, vuelve a la cita con el error y con
     * lo que había escrito el médico; si ni siquiera se puede abrir la cita, muestra solo el error.
     */
    private static String registrar(FormularioRealizacion formulario, RealizacionControlador controlador) {
        RespuestaRealizacion respuesta = controlador.registrar(formulario);
        if (respuesta.esCorrecta()) {
            return VistaRealizacionHtml.detalle(formulario, respuesta, AVISO_REGISTRADA, null);
        }
        RespuestaRealizacion cita = controlador.verCita(formulario.idMedico(), formulario.idCita());
        return cita.esCorrecta()
                ? VistaRealizacionHtml.detalle(formulario, cita, null, respuesta)
                : VistaRealizacionHtml.detalle(formulario, respuesta, null, null);
    }
}

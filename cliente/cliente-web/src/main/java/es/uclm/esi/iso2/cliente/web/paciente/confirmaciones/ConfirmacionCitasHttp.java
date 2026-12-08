package es.uclm.esi.iso2.cliente.web.paciente.confirmaciones;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU02 - Confirmación de citas programadas.
 *
 * <ul>
 *   <li>{@code GET /confirmar-citas}: acceso, o agenda del paciente si llega el paciente.</li>
 *   <li>{@code POST /confirmar-citas/confirmar}: confirma las citas marcadas y vuelve a mostrar la agenda
 *       actualizada. Un {@code GET} a esta ruta solo muestra la agenda, no confirma.</li>
 * </ul>
 *
 * <p>Cada casilla de la agenda se llama {@value #PREFIJO_CITA} más su número de fila y lleva como valor el
 * identificador de la cita, porque los campos del formulario se leen sin repetir nombres.</p>
 */
public final class ConfirmacionCitasHttp {

    public static final String RUTA_CONFIRMAR_CITAS = "/confirmar-citas";
    public static final String RUTA_CONFIRMAR = RUTA_CONFIRMAR_CITAS + "/confirmar";
    static final String PREFIJO_CITA = "cita-";

    private ConfirmacionCitasHttp() {
    }

    public static void atender(HttpExchange intercambio, ConfirmacionCitasControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idPaciente = campos.get("idPaciente");
        String html;
        if (estaVacio(idPaciente)) {
            html = VistaConfirmacionCitasHtml.acceso();
        } else if (RUTA_CONFIRMAR.equals(ruta) && UtilidadesHttp.esPost(intercambio)) {
            html = confirmar(controlador, idPaciente, citasMarcadas(campos));
        } else {
            html = VistaConfirmacionCitasHtml.agenda(idPaciente, controlador.consultarAgenda(idPaciente), null, null);
        }
        UtilidadesHttp.responder(intercambio, html);
    }

    /** Valores de las casillas marcadas, en el orden de las filas. */
    static List<String> citasMarcadas(Map<String, String> campos) {
        return campos.entrySet().stream()
                .filter(campo -> campo.getKey().startsWith(PREFIJO_CITA))
                .sorted(Map.Entry.comparingByKey())
                .map(Map.Entry::getValue)
                .toList();
    }

    private static String confirmar(ConfirmacionCitasControlador controlador, String idPaciente, List<String> citas) {
        RespuestaConfirmacionCitas respuesta = controlador.confirmar(idPaciente, citas);
        if (respuesta.esCorrecta()) {
            // La agenda ya actualizada viene con la confirmación: no hace falta volver a pedirla
            return VistaConfirmacionCitasHtml.agenda(idPaciente,
                    RespuestaConfirmacionCitas.conAgenda(respuesta.confirmacion().agenda()),
                    respuesta.confirmacion().aviso(), null);
        }
        return VistaConfirmacionCitasHtml.agenda(idPaciente, controlador.consultarAgenda(idPaciente), null, respuesta);
    }
}

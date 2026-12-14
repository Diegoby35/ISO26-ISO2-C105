package es.uclm.esi.iso2.cliente.web.administrador.reportes;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.administrador.reportes.ArchivoReporte;

/**
 * Atiende las peticiones HTTP del CU38 - Reportes de uso. Solo hay consultas, así que todas las rutas son
 * {@code GET} y ninguna cambia datos de la aplicación (solo se registra la generación en la auditoría, D-55).
 *
 * <ul>
 *   <li>{@code GET /reportes-uso}: formulario de periodo y tipo de usuario y, si llega el periodo, el reporte.</li>
 *   <li>{@code GET /reportes-uso/descargar}: el mismo reporte como fichero CSV o PDF (CA2); si hay un error,
 *       vuelve a la página con el mensaje.</li>
 * </ul>
 */
public final class ReportesUsoHttp {

    public static final String RUTA_REPORTES = "/reportes-uso";
    public static final String RUTA_DESCARGAR = RUTA_REPORTES + "/descargar";

    private ReportesUsoHttp() {
    }

    public static void atender(HttpExchange intercambio, ReportesUsoControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        FiltrosFormulario filtros = new FiltrosFormulario(campos.get("idAdministrador"), campos.get("periodo"),
                campos.get("desde"), campos.get("hasta"), campos.get("tipoUsuario"));
        if (estaVacio(filtros.idAdministrador()) || estaVacio(filtros.periodo())) {
            UtilidadesHttp.responder(intercambio, VistaReportesUsoHtml.formulario(filtros));
            return;
        }
        if (RUTA_DESCARGAR.equals(ruta)) {
            RespuestaReportesUso descarga = controlador.descargar(filtros.idAdministrador(), filtros.periodo(),
                    filtros.desde(), filtros.hasta(), filtros.tipoUsuario(), campos.get("formato"));
            if (descarga.esCorrecta()) {
                enviarArchivo(intercambio, descarga.archivo());
                return;
            }
            UtilidadesHttp.responder(intercambio, VistaReportesUsoHtml.reporte(filtros, descarga));
            return;
        }
        RespuestaReportesUso respuesta = controlador.generar(filtros.idAdministrador(), filtros.periodo(),
                filtros.desde(), filtros.hasta(), filtros.tipoUsuario());
        UtilidadesHttp.responder(intercambio, VistaReportesUsoHtml.reporte(filtros, respuesta));
    }

    private static void enviarArchivo(HttpExchange intercambio, ArchivoReporte archivo) throws IOException {
        byte[] bytes = archivo.contenido();
        intercambio.getResponseHeaders().set("Content-Type", archivo.tipoMime());
        intercambio.getResponseHeaders().set("Content-Disposition",
                "attachment; filename=\"" + archivo.nombre() + "\"");
        intercambio.sendResponseHeaders(200, bytes.length);
        try (OutputStream salida = intercambio.getResponseBody()) {
            salida.write(bytes);
        }
    }

    /** Lo que escribió el administrador en el formulario, tal cual, para volver a rellenarlo. */
    public record FiltrosFormulario(String idAdministrador, String periodo, String desde, String hasta,
                                    String tipoUsuario) {
    }
}

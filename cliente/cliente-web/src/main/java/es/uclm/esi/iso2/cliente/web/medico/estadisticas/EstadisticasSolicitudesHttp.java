package es.uclm.esi.iso2.cliente.web.medico.estadisticas;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;

/**
 * Atiende las peticiones HTTP del CU22 - Estadísticas de solicitudes del médico. Solo hay consultas, así que
 * todas las rutas son {@code GET} y ninguna cambia datos.
 *
 * <ul>
 *   <li>{@code GET /estadisticas-solicitudes}: formulario de filtros y, si llega el periodo, las estadísticas.</li>
 *   <li>{@code GET /estadisticas-solicitudes/exportar}: las mismas estadísticas como fichero CSV; si hay un
 *       error, vuelve a la página con el mensaje.</li>
 * </ul>
 */
public final class EstadisticasSolicitudesHttp {

    public static final String RUTA_ESTADISTICAS = "/estadisticas-solicitudes";
    public static final String RUTA_EXPORTAR = RUTA_ESTADISTICAS + "/exportar";

    /** Marca de orden de bytes para que la hoja de cálculo abra el CSV como UTF-8 y respete las tildes. */
    private static final String BOM = "﻿";

    private EstadisticasSolicitudesHttp() {
    }

    public static void atender(HttpExchange intercambio, EstadisticasSolicitudesControlador controlador)
            throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        FiltrosFormulario filtros = new FiltrosFormulario(campos.get("idMedico"), campos.get("desde"),
                campos.get("hasta"), campos.get("codigoTipoPrueba"), campos.get("prioridad"));
        List<TipoPrueba> tipos = controlador.tiposDePrueba();
        if (estaVacio(filtros.idMedico()) || (estaVacio(filtros.desde()) && estaVacio(filtros.hasta()))) {
            UtilidadesHttp.responder(intercambio, VistaEstadisticasSolicitudesHtml.formulario(filtros, tipos));
            return;
        }
        RespuestaEstadisticasSolicitudes respuesta = controlador.consultar(filtros.idMedico(), filtros.desde(),
                filtros.hasta(), filtros.codigoTipoPrueba(), filtros.prioridad());
        if (RUTA_EXPORTAR.equals(ruta) && respuesta.esCorrecta()) {
            responderCsv(intercambio, ExportadorCsvEstadisticasSolicitudes.nombreFichero(respuesta.estadisticas()),
                    ExportadorCsvEstadisticasSolicitudes.exportar(respuesta.estadisticas()));
            return;
        }
        UtilidadesHttp.responder(intercambio, VistaEstadisticasSolicitudesHtml.estadisticas(filtros, tipos, respuesta));
    }

    private static void responderCsv(HttpExchange intercambio, String nombre, String csv) throws IOException {
        byte[] bytes = (BOM + csv).getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().set("Content-Type", "text/csv; charset=utf-8");
        intercambio.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + nombre + "\"");
        intercambio.sendResponseHeaders(200, bytes.length);
        try (OutputStream salida = intercambio.getResponseBody()) {
            salida.write(bytes);
        }
    }

    /** Lo que escribió el usuario en el formulario, tal cual, para volver a rellenarlo. */
    public record FiltrosFormulario(String idMedico, String desde, String hasta, String codigoTipoPrueba,
                                    String prioridad) {
    }
}

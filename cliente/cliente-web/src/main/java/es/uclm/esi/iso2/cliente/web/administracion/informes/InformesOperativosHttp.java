package es.uclm.esi.iso2.cliente.web.administracion.informes;

import static es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp.estaVacio;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;

/**
 * Atiende las peticiones HTTP del CU31 - Informes operativos. Solo hay consultas, así que todas las rutas son
 * {@code GET} y ninguna cambia datos.
 *
 * <ul>
 *   <li>{@code GET /informes-operativos}: formulario de filtros y, si llega el periodo, el informe.</li>
 *   <li>{@code GET /informes-operativos/exportar}: el mismo informe como fichero CSV (CA3); si hay un error,
 *       vuelve a la página con el mensaje.</li>
 * </ul>
 */
public final class InformesOperativosHttp {

    public static final String RUTA_INFORMES = "/informes-operativos";
    public static final String RUTA_EXPORTAR = RUTA_INFORMES + "/exportar";

    /** Marca de orden de bytes para que la hoja de cálculo abra el CSV como UTF-8 y respete las tildes. */
    private static final String BOM = "﻿";

    private InformesOperativosHttp() {
    }

    public static void atender(HttpExchange intercambio, InformesOperativosControlador controlador)
            throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        FiltrosFormulario filtros = new FiltrosFormulario(campos.get("idAdministrativo"), campos.get("desde"),
                campos.get("hasta"), campos.get("idMedico"), campos.get("codigoTipoPrueba"));
        if (estaVacio(filtros.idAdministrativo()) || (estaVacio(filtros.desde()) && estaVacio(filtros.hasta()))) {
            UtilidadesHttp.responder(intercambio, VistaInformesOperativosHtml.formulario(filtros));
            return;
        }
        RespuestaInformeOperativo respuesta = controlador.generar(filtros.idAdministrativo(), filtros.desde(),
                filtros.hasta(), filtros.idMedico(), filtros.codigoTipoPrueba());
        if (RUTA_EXPORTAR.equals(ruta) && respuesta.esCorrecta()) {
            responderCsv(intercambio, ExportadorCsvInformeOperativo.nombreFichero(respuesta.informe()),
                    ExportadorCsvInformeOperativo.exportar(respuesta.informe()));
            return;
        }
        UtilidadesHttp.responder(intercambio, VistaInformesOperativosHtml.informe(filtros, respuesta));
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
    public record FiltrosFormulario(String idAdministrativo, String desde, String hasta, String idMedico,
                                    String codigoTipoPrueba) {
    }
}

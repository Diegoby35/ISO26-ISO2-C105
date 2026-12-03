package es.uclm.esi.iso2.cliente.web.administracion.seguimiento;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.util.List;

import es.uclm.esi.iso2.cliente.web.administracion.seguimiento.RespuestaSeguimientoCitas.TipoError;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoGeneracionSeguimiento;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoNecesidadCita;

/**
 * Generador de HTML de las citas de seguimiento pendientes de asignación (CU13). Todo dato externo pasa por
 * {@code escapar}.
 */
public final class VistaSeguimientoCitasHtml {

    private static final String TITULO = "CU13 - Citas de seguimiento pendientes de asignar";

    private VistaSeguimientoCitasHtml() {
    }

    public static String enlaceSeguimientoCitas(String idAdministrativo) {
        return SeguimientoCitasHttp.RUTA_SEGUIMIENTO_CITAS + "?idAdministrativo=" + url(idAdministrativo);
    }

    /** Acceso inicial solicitando el identificador administrativo del SSO simulado. */
    public static String acceso() {
        return cabecera(TITULO)
                + "<form method=\"get\" action=\"" + SeguimientoCitasHttp.RUTA_SEGUIMIENTO_CITAS + "\">\n"
                + campo("idAdministrativo", "Administrativo (identificador del SSO simulado)", "")
                + "<button type=\"submit\">Consultar citas de seguimiento</button>\n</form>\n"
                + pie();
    }

    /**
     * Listado de necesidades pendientes. {@code generacion} es el resultado de lanzar la generación a mano, o
     * null si solo se consulta.
     */
    public static String listado(String idAdmin, RespuestaSeguimientoCitas pendientes,
                                 RespuestaSeguimientoCitas generacion) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!pendientes.esCorrecta()) {
            return html.append(mensajeError(pendientes))
                    .append("<p><a href=\"").append(SeguimientoCitasHttp.RUTA_SEGUIMIENTO_CITAS)
                    .append("\">Volver al acceso</a></p>\n").append(pie()).toString();
        }
        if (generacion != null) {
            html.append(generacion.esCorrecta() ? aviso(resumen(generacion.generacion())) : mensajeError(generacion));
        }
        html.append("<p>El sistema genera estas necesidades solo, al vencer cada revisión de una prescripción "
                + "de seguimiento. Admisión las asigna después como citas.</p>\n")
                .append("<form method=\"post\" action=\"").append(SeguimientoCitasHttp.RUTA_GENERAR).append("\">")
                .append(oculto("idAdministrativo", idAdmin))
                .append("<button type=\"submit\">Generar ahora</button></form>\n")
                .append(tabla(pendientes.pendientes().necesidades()))
                .append(pie());
        return html.toString();
    }

    private static String resumen(ResultadoGeneracionSeguimiento r) {
        return "Generación terminada: " + r.nuevas().size() + " necesidades nuevas, "
                + r.prescripcionesEvaluadas() + " prescripciones evaluadas, "
                + r.prescripcionesOmitidas() + " omitidas por no ser válidas.";
    }

    private static String tabla(List<ResultadoNecesidadCita> necesidades) {
        if (necesidades.isEmpty()) {
            return "<p>No hay citas de seguimiento pendientes de asignar.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr>")
                .append("<th>ID</th><th>Paciente</th><th>Prueba</th><th>Prescripción</th>")
                .append("<th>Revisión</th><th>Fecha prevista</th><th>Estado</th>")
                .append("</tr></thead>\n<tbody>\n");
        for (ResultadoNecesidadCita n : necesidades) {
            html.append("<tr><td>").append(escapar(n.idNecesidad()))
                    .append("</td><td>").append(escapar(n.idPaciente()))
                    .append("</td><td>").append(escapar(n.codigoTipoPrueba()))
                    .append("</td><td>").append(escapar(n.idPrescripcion()))
                    .append("</td><td>").append(n.numeroRevision())
                    .append("</td><td>").append(escapar(n.fechaPrevista().toString()))
                    .append("</td><td>").append(escapar(n.estado().name()))
                    .append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String mensajeError(RespuestaSeguimientoCitas respuesta) {
        return error(tituloError(respuesta.error()), respuesta.mensajeError());
    }

    private static String tituloError(TipoError tipo) {
        return switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }
}

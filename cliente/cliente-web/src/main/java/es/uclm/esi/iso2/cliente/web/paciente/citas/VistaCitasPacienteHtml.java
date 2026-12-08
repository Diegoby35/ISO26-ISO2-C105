package es.uclm.esi.iso2.cliente.web.paciente.citas;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import es.uclm.esi.iso2.cliente.web.paciente.citas.RespuestaCitasPaciente.TipoError;
import es.uclm.esi.iso2.cliente.web.paciente.confirmaciones.VistaConfirmacionCitasHtml;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.citas.ResultadoCita;
import es.uclm.esi.iso2.servidor.paciente.citas.ResultadoCitasProgramadas;

/**
 * HTML del CU01 - Consulta de citas programadas. Las citas se muestran en tres bloques (próximas, realizadas y
 * otras) para distinguir de un vistazo las futuras de las realizadas (CA3), con su fecha, hora, lugar, tipo de
 * prueba y estado (CA2). Las citas que el paciente ha confirmado en el CU02 llevan «Confirmada» junto al estado
 * (D-45). Todo dato externo pasa por {@code escapar}. Solo muestra lo que envía el servidor (D-05).
 */
public final class VistaCitasPacienteHtml {

    static final String TITULO = "CU01 - Mis citas";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final Map<TipoCita, String> TIPOS = Map.of(
            TipoCita.CONSULTA, "Consulta",
            TipoCita.PRUEBA_DIAGNOSTICA, "Prueba diagnóstica");
    private static final Map<EstadoCita, String> ESTADOS = Map.of(
            EstadoCita.PROGRAMADA, "Programada",
            EstadoCita.REPROGRAMADA, "Reprogramada",
            EstadoCita.REALIZADA, "Realizada",
            EstadoCita.CANCELADA, "Cancelada");

    private VistaCitasPacienteHtml() {
    }

    /** Enlace a las citas de un paciente, para el menú o para otros casos de uso. */
    public static String enlaceCitas(String idPaciente) {
        return CitasPacienteHttp.RUTA_MIS_CITAS + "?idPaciente=" + url(idPaciente);
    }

    /** Formulario de acceso con el paciente (SSO simulado). */
    public static String acceso() {
        return cabecera(TITULO)
                + "<form method=\"get\" action=\"" + CitasPacienteHttp.RUTA_MIS_CITAS + "\">\n"
                + campo("idPaciente", "Paciente (identificador del SSO simulado)", null)
                + "<button type=\"submit\">Ver mis citas</button>\n</form>\n"
                + pie();
    }

    /** Citas del paciente con los filtros aplicados, o el error que impide verlas. */
    public static String citas(String idPaciente, FiltrosCitas filtros, RespuestaCitasPaciente respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            html.append(error(tituloError(respuesta.tipoError()), respuesta.mensaje()));
            if (respuesta.tipoError() == TipoError.PERMISOS) {
                return html.append("<p><a href=\"").append(CitasPacienteHttp.RUTA_MIS_CITAS)
                        .append("\">Volver al acceso</a></p>\n").append(pie()).toString();
            }
            return html.append(formularioFiltros(idPaciente, filtros)).append(pie()).toString();
        }
        ResultadoCitasProgramadas citas = respuesta.citas();
        return html.append("<p>Paciente: <strong>").append(escapar(citas.idPaciente())).append("</strong></p>\n")
                .append("<p><a href=\"").append(VistaConfirmacionCitasHtml.enlaceConfirmarCitas(citas.idPaciente()))
                .append("\">Confirmar mis próximas citas (CU02)</a></p>\n")
                .append(formularioFiltros(idPaciente, filtros))
                .append(bloque("Próximas citas", citas.proximas(), "No tiene citas próximas."))
                .append(bloque("Citas realizadas", citas.realizadas(), "No tiene citas realizadas."))
                .append(bloque("Otras citas (canceladas o pasadas sin realizar)", citas.otras(), "No tiene otras citas."))
                .append(pie()).toString();
    }

    private static String formularioFiltros(String idPaciente, FiltrosCitas filtros) {
        return "<form method=\"get\" action=\"" + CitasPacienteHttp.RUTA_MIS_CITAS + "\">\n"
                + oculto("idPaciente", idPaciente) + "\n"
                + campo("desde", "Desde", "date", filtros.desde())
                + campo("hasta", "Hasta", "date", filtros.hasta())
                + desplegable("tipo", "Tipo", TipoCita.values(), TIPOS, filtros.tipo())
                + desplegable("estado", "Estado", EstadoCita.values(), ESTADOS, filtros.estado())
                + "<button type=\"submit\">Filtrar</button>\n"
                + "<a href=\"" + enlaceCitas(idPaciente) + "\">Quitar filtros</a>\n</form>\n";
    }

    private static <E extends Enum<E>> String desplegable(String nombre, String etiqueta, E[] valores,
                                                           Map<E, String> nombres, String elegido) {
        StringBuilder html = new StringBuilder("<label for=\"").append(nombre).append("\">").append(etiqueta)
                .append("</label>\n<select id=\"").append(nombre).append("\" name=\"").append(nombre).append("\">\n")
                .append("<option value=\"\">Todos</option>\n");
        for (E valor : valores) {
            html.append("<option value=\"").append(valor.name()).append('"')
                    .append(valor.name().equals(elegido) ? " selected" : "")
                    .append('>').append(nombres.get(valor)).append("</option>\n");
        }
        return html.append("</select>\n").toString();
    }

    private static String bloque(String titulo, List<ResultadoCita> citas, String vacio) {
        StringBuilder html = new StringBuilder("<h2>").append(titulo).append(" (").append(citas.size()).append(")</h2>\n");
        if (citas.isEmpty()) {
            return html.append("<p>").append(vacio).append("</p>\n").toString();
        }
        html.append("<table>\n<thead><tr><th>Fecha</th><th>Hora</th><th>Lugar</th><th>Tipo de prueba</th>")
                .append("<th>Estado</th></tr></thead>\n<tbody>\n");
        for (ResultadoCita cita : citas) {
            html.append("<tr><td>").append(cita.fechaHora().format(FECHA))
                    .append("</td><td>").append(cita.fechaHora().format(HORA))
                    .append("</td><td>").append(escapar(cita.lugar()))
                    .append("</td><td>").append(escapar(cita.tipoPrueba()))
                    .append("</td><td>").append(ESTADOS.get(cita.estado()))
                    .append(cita.confirmada() ? " · Confirmada" : "")
                    .append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String tituloError(TipoError tipo) {
        return switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los filtros";
        };
    }
}

package es.uclm.esi.iso2.cliente.web.paciente.informes;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import es.uclm.esi.iso2.cliente.web.paciente.historial.VistaHistorialPruebasHtml;
import es.uclm.esi.iso2.cliente.web.paciente.informes.RespuestaAvisosInformes.TipoError;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.paciente.informes.ResultadoAvisoInforme;

/**
 * HTML del CU06 - Notificación de disponibilidad de informes (D-17, D-49). Todo dato externo pasa por
 * {@code escapar}. El aviso no muestra el contenido del informe: el enlace "Ver informe" abre el detalle de la prueba
 * del CU07 ({@link VistaHistorialPruebasHtml#enlacePrueba}), que es quien lo enseña. Abrirlo no marca el aviso como
 * leído (un GET no cambia datos): para eso está el botón, que hace un POST.
 */
public final class VistaAvisosInformesHtml {

    static final String TITULO = "CU06 - Avisos de informes disponibles";
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaAvisosInformesHtml() {
    }

    /** Enlace a los avisos de un paciente, para el menú o para otros casos de uso. */
    public static String enlaceAvisos(String idPaciente) {
        return AvisosInformesHttp.RUTA_AVISOS_INFORMES + "?idPaciente=" + url(idPaciente);
    }

    /** Formulario de acceso con el paciente (SSO simulado). */
    public static String acceso(String idPaciente) {
        return cabecera(TITULO) + formularioPaciente(idPaciente) + pie();
    }

    /** Avisos del paciente con el resultado de la última acción. */
    public static String avisos(String idPaciente, RespuestaAvisosInformes respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (respuesta.mensajeExito() != null) {
            html.append(aviso(respuesta.mensajeExito()));
        }
        if (!respuesta.esCorrecta()) {
            html.append(error(tituloError(respuesta.error()), respuesta.mensajeError()));
        }
        if (respuesta.avisos() == null) {
            return html.append(formularioPaciente(idPaciente)).append(pie()).toString();
        }
        html.append("<p>Paciente: <strong>").append(escapar(idPaciente)).append("</strong></p>\n")
                .append(tablaAvisos(idPaciente, respuesta.avisos()))
                .append("<p>También puede ver todos sus resultados en <a href=\"")
                .append(VistaHistorialPruebasHtml.enlaceHistorial(idPaciente))
                .append("\">mi historial de pruebas</a>.</p>\n")
                .append(pie());
        return html.toString();
    }

    private static String tablaAvisos(String idPaciente, List<ResultadoAvisoInforme> avisos) {
        if (avisos.isEmpty()) {
            return "<p>No tiene avisos de informes. Le avisaremos cuando el médico firme el informe de una de sus "
                    + "pruebas.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Fecha del aviso</th><th>Prueba</th>"
                + "<th>Aviso</th><th>Enviado por</th><th>Estado</th><th></th></tr></thead>\n<tbody>\n");
        for (ResultadoAvisoInforme aviso : avisos) {
            html.append("<tr><td>").append(fecha(aviso.fechaEnvio()))
                    .append("</td><td>").append(escapar(aviso.nombrePrueba()))
                    .append("</td><td>").append(textoAviso(aviso))
                    .append("</td><td>").append(nombreCanal(aviso.canal()))
                    .append("</td><td>").append(aviso.leido() ? "Leído" : "<strong>Nuevo</strong>")
                    .append("</td><td><a href=\"").append(VistaHistorialPruebasHtml.enlacePrueba(idPaciente, aviso.idCita()))
                    .append("\">Ver informe</a>");
            if (!aviso.leido()) {
                html.append("\n<form method=\"post\" action=\"").append(AvisosInformesHttp.RUTA_MARCAR_LEIDO).append("\">")
                        .append(oculto("idPaciente", idPaciente))
                        .append(oculto("idAviso", aviso.idAviso()))
                        .append("<button type=\"submit\">Marcar como leído</button></form>");
            }
            html.append("</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String textoAviso(ResultadoAvisoInforme aviso) {
        return aviso.actualizacion()
                ? "Informe actualizado (versión " + aviso.versionInforme() + ")"
                : "Informe disponible";
    }

    /** Nombre legible del canal. */
    static String nombreCanal(CanalNotificacion canal) {
        return switch (canal) {
            case APP_MOVIL -> "App móvil";
            case CORREO_ELECTRONICO -> "Correo electrónico";
            case SMS -> "SMS";
        };
    }

    private static String formularioPaciente(String idPaciente) {
        return "<form method=\"get\" action=\"" + AvisosInformesHttp.RUTA_AVISOS_INFORMES + "\">\n"
                + campo("idPaciente", "Paciente (identificador del SSO simulado)", idPaciente)
                + "<button type=\"submit\">Ver mis avisos</button>\n</form>\n";
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora.format(FORMATO);
    }

    private static String tituloError(TipoError tipo) {
        return switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }
}

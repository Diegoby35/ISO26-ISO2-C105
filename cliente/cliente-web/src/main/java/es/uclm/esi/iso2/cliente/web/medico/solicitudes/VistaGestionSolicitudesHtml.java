package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.format.DateTimeFormatter;
import java.util.List;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoGestionSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Vista del CU14: genera el HTML de la lista de solicitudes del médico, del formulario de modificación y
 * de la confirmación de borrado. Qué solicitudes tienen acciones lo decide el servidor
 * ({@link ResultadoGestionSolicitud#gestionable()}), no la vista. Todo texto que viene de fuera se escapa.
 */
public final class VistaGestionSolicitudesHtml {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaGestionSolicitudesHtml() {
    }

    /** Formulario para indicar el médico, mientras no exista el inicio de sesión (D-17). */
    public static String identificacion(String idMedico) {
        return cabecera("Mis solicitudes de pruebas")
                + "<form method=\"get\" action=\"" + GestionSolicitudesHttp.RUTA_MIS_SOLICITUDES + "\">\n"
                + campo("idMedico", "Médico (identificador del SSO simulado)", idMedico)
                + "<button type=\"submit\">Ver mis solicitudes</button>\n</form>\n" + pie();
    }

    /**
     * Lista de solicitudes del médico. Las que el servidor marca como gestionables tienen los enlaces
     * para modificarlas o eliminarlas.
     *
     * @param idMedico  médico que consulta
     * @param respuesta respuesta con sus solicitudes, o con el error
     * @param mensaje   confirmación de la última operación, o null
     */
    public static String listado(String idMedico, RespuestaGestionSolicitudes respuesta, String mensaje) {
        if (!respuesta.esCorrecta()) {
            return cabecera("Mis solicitudes de pruebas") + error(respuesta)
                    + "<p><a href=\"" + GestionSolicitudesHttp.RUTA_MIS_SOLICITUDES + "\">Volver</a></p>\n" + pie();
        }
        StringBuilder html = new StringBuilder(cabecera("Mis solicitudes de pruebas"));
        if (mensaje != null) {
            html.append(aviso(mensaje));
        }
        html.append("<p>Médico: <strong>").append(escapar(idMedico)).append("</strong>. Solo se pueden modificar ")
                .append("o eliminar las solicitudes pendientes.</p>\n");
        if (respuesta.solicitudes().isEmpty()) {
            html.append("<p>No tiene solicitudes de pruebas.</p>\n");
        } else {
            html.append("<table>\n<tr><th>Solicitud</th><th>Fecha</th><th>Paciente</th><th>Prueba</th>")
                    .append("<th>Prioridad</th><th>Estado</th><th>Acciones</th></tr>\n");
            for (ResultadoGestionSolicitud s : respuesta.solicitudes()) {
                html.append("<tr><td>").append(escapar(s.idSolicitud())).append("</td><td>")
                        .append(s.fechaSolicitud().format(FECHA)).append("</td><td>")
                        .append(escapar(s.idPaciente())).append("</td><td>")
                        .append(escapar(s.nombreTipoPrueba())).append("</td><td>")
                        .append(s.prioridad()).append("</td><td>").append(s.estado()).append("</td><td>")
                        .append(s.gestionable() ? acciones(idMedico, s) : "").append("</td></tr>\n");
            }
            html.append("</table>\n");
        }
        html.append("<p><a href=\"").append(enlaceMisSolicitudes(idMedico)).append("\">Actualizar</a></p>\n");
        return html.append(pie()).toString();
    }

    /**
     * Pantalla de modificación de una solicitud recién consultada: el formulario con sus datos actuales,
     * o un aviso si el servidor dice que ya no se puede modificar.
     */
    public static String modificar(String idMedico, List<TipoPrueba> tipos, RespuestaGestionSolicitudes respuesta) {
        if (!respuesta.esCorrecta()) {
            return error(idMedico, respuesta);
        }
        ResultadoGestionSolicitud solicitud = respuesta.solicitud();
        if (!solicitud.gestionable()) {
            return noGestionable(idMedico, solicitud, "modificar");
        }
        return formularioModificacion(idMedico, tipos, FormularioModificacion.desde(solicitud), null);
    }

    /**
     * Formulario de modificación con los datos indicados. Tras un error conserva lo que el médico había
     * escrito, para que lo corrija sin volver a rellenarlo.
     *
     * @param idMedico médico que modifica
     * @param tipos    tipos de prueba del catálogo
     * @param datos    datos a mostrar en el formulario
     * @param ultimoEnvio respuesta con el error del último envío, o null si es la primera vez
     */
    public static String formularioModificacion(String idMedico, List<TipoPrueba> tipos, FormularioModificacion datos,
                                                RespuestaGestionSolicitudes ultimoEnvio) {
        StringBuilder html = new StringBuilder(cabecera("Modificar solicitud " + escapar(datos.idSolicitud())));
        if (ultimoEnvio != null && !ultimoEnvio.esCorrecta()) {
            html.append(error(ultimoEnvio));
        }
        html.append("<form method=\"post\" action=\"").append(GestionSolicitudesHttp.RUTA_MODIFICAR).append("\">\n")
                .append(oculto("idMedico", idMedico)).append(oculto("idSolicitud", datos.idSolicitud())).append('\n')
                .append("<label for=\"codigoTipoPrueba\">Tipo de prueba</label>\n")
                .append("<select id=\"codigoTipoPrueba\" name=\"codigoTipoPrueba\">\n");
        for (TipoPrueba tipo : tipos) {
            html.append("<option value=\"").append(escapar(tipo.codigo())).append('"')
                    .append(tipo.codigo().equals(datos.codigoTipoPrueba()) ? " selected" : "").append('>')
                    .append(escapar(tipo.nombre())).append(" (").append(tipo.modalidad()).append(")</option>\n");
        }
        html.append("</select>\n")
                .append("<label for=\"indicacionClinica\">Indicación clínica</label>\n")
                .append("<textarea id=\"indicacionClinica\" name=\"indicacionClinica\">")
                .append(escapar(datos.indicacionClinica())).append("</textarea>\n")
                .append("<label for=\"justificacion\">Justificación</label>\n")
                .append("<textarea id=\"justificacion\" name=\"justificacion\">")
                .append(escapar(datos.justificacion())).append("</textarea>\n")
                .append("<fieldset><legend>Prioridad</legend>\n");
        for (Prioridad prioridad : Prioridad.values()) {
            html.append("<label><input type=\"radio\" name=\"prioridad\" value=\"").append(prioridad).append('"')
                    .append(prioridad.name().equals(datos.prioridad()) ? " checked" : "").append("> ")
                    .append(prioridad).append("</label>\n");
        }
        html.append("</fieldset>\n<button type=\"submit\">Guardar cambios</button>\n</form>\n")
                .append(volver(idMedico));
        return html.append(pie()).toString();
    }

    /**
     * Confirmación antes de eliminar una solicitud: sus datos y el botón para confirmar, o un aviso si el
     * servidor dice que ya no se puede eliminar.
     */
    public static String confirmarEliminacion(String idMedico, RespuestaGestionSolicitudes respuesta) {
        if (!respuesta.esCorrecta()) {
            return error(idMedico, respuesta);
        }
        ResultadoGestionSolicitud s = respuesta.solicitud();
        if (!s.gestionable()) {
            return noGestionable(idMedico, s, "eliminar");
        }
        return cabecera("Eliminar solicitud " + escapar(s.idSolicitud()))
                + "<p>¿Seguro que quiere eliminar esta solicitud? Quedará <strong>CANCELADA</strong> y se conservará "
                + "en el historial del paciente.</p>\n" + detalle(s)
                + "<form method=\"post\" action=\"" + GestionSolicitudesHttp.RUTA_ELIMINAR + "\">"
                + oculto("idMedico", idMedico) + oculto("idSolicitud", s.idSolicitud())
                + "<button type=\"submit\">Confirmar eliminación</button></form>\n" + volver(idMedico) + pie();
    }

    /** Página de error de una operación, con el enlace para volver a la lista. */
    public static String error(String idMedico, RespuestaGestionSolicitudes respuesta) {
        return cabecera("Mis solicitudes de pruebas") + error(respuesta) + volver(idMedico) + pie();
    }

    /** Enlace a la lista de solicitudes de un médico. */
    public static String enlaceMisSolicitudes(String idMedico) {
        return GestionSolicitudesHttp.RUTA_MIS_SOLICITUDES + "?idMedico=" + url(idMedico);
    }

    private static String acciones(String idMedico, ResultadoGestionSolicitud s) {
        String parametros = "?idMedico=" + url(idMedico) + "&amp;idSolicitud=" + url(s.idSolicitud());
        return "<a href=\"" + GestionSolicitudesHttp.RUTA_MODIFICAR + parametros + "\">Modificar</a> · "
                + "<a href=\"" + GestionSolicitudesHttp.RUTA_ELIMINAR + parametros + "\">Eliminar</a>";
    }

    private static String noGestionable(String idMedico, ResultadoGestionSolicitud s, String operacion) {
        return cabecera("Solicitud " + escapar(s.idSolicitud()))
                + "<p>No se puede " + operacion + " esta solicitud porque está " + s.estado()
                + ": solo se gestionan las solicitudes pendientes.</p>\n" + detalle(s) + volver(idMedico) + pie();
    }

    private static String detalle(ResultadoGestionSolicitud s) {
        return "<ul>\n<li>Paciente: " + escapar(s.idPaciente()) + "</li>\n"
                + "<li>Prueba: " + escapar(s.nombreTipoPrueba()) + "</li>\n"
                + "<li>Indicación clínica: " + escapar(s.indicacionClinica()) + "</li>\n"
                + "<li>Justificación: " + escapar(s.justificacion()) + "</li>\n"
                + "<li>Prioridad: " + s.prioridad() + "</li>\n"
                + "<li>Fecha: " + s.fechaSolicitud().format(FECHA) + "</li>\n"
                + "<li>Estado: " + s.estado() + "</li>\n</ul>\n";
    }

    private static String volver(String idMedico) {
        return "<p><a href=\"" + enlaceMisSolicitudes(idMedico) + "\">Volver a mis solicitudes</a></p>\n";
    }

    private static String error(RespuestaGestionSolicitudes respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        return PaginaHtml.error(titulo, respuesta.mensaje());
    }
}

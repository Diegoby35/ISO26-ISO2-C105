package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;

import java.util.List;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Vista del CU11: genera el HTML del formulario y de la confirmación. Todo texto que viene de
 * fuera se escapa antes de insertarlo en la página.
 */
public final class VistaSolicitudPruebaHtml {

    private VistaSolicitudPruebaHtml() {
    }

    /**
     * Formulario de solicitud vacío o con el error del último envío.
     *
     * @param tipos     tipos de prueba del catálogo
     * @param respuesta respuesta con error del último envío, o null si es la primera vez
     */
    public static String formulario(List<TipoPrueba> tipos, RespuestaSolicitud respuesta) {
        return formulario(tipos, respuesta, null, null);
    }

    /**
     * Formulario de solicitud que conserva lo que el médico ya había escrito, para que corrija el error
     * sin volver a rellenarlo todo.
     *
     * @param tipos      tipos de prueba del catálogo
     * @param respuesta  respuesta con error del último envío, o null si es la primera vez
     * @param idMedico   médico del último envío, o null
     * @param anterior   datos del último envío, o null
     */
    public static String formulario(List<TipoPrueba> tipos, RespuestaSolicitud respuesta, String idMedico,
                                    FormularioSolicitud anterior) {
        FormularioSolicitud datos = anterior != null ? anterior : new FormularioSolicitud(null, null, null, null, null);
        StringBuilder html = new StringBuilder(cabecera("Solicitar prueba diagnóstica"));
        if (respuesta != null && !respuesta.esCorrecta()) {
            String titulo = respuesta.tipoError() == RespuestaSolicitud.TipoError.PERMISOS
                    ? "Sin permisos" : "Revise los datos";
            html.append(PaginaHtml.error(titulo, respuesta.mensaje()));
        }
        html.append("<form method=\"post\" action=\"").append(SolicitudesHttp.RUTA_SOLICITUDES).append("\">\n")
                .append(campo("idMedico", "Médico (identificador del SSO simulado)", idMedico))
                .append(campo("idPaciente", "Paciente", datos.idPaciente()))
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
        html.append("</fieldset>\n<button type=\"submit\">Enviar solicitud</button>\n</form>\n");
        return html.append(pie()).toString();
    }

    /** Confirmación con el identificador, el estado y los requisitos para informar al paciente. */
    public static String confirmacion(ResultadoSolicitud resultado) {
        RequisitosPrueba req = resultado.requisitos();
        StringBuilder html = new StringBuilder(cabecera("Solicitud registrada"))
                .append("<p>Identificador: <strong>").append(escapar(resultado.idSolicitud())).append("</strong></p>\n")
                .append("<p>Estado: <strong>").append(resultado.estado()).append("</strong></p>\n")
                .append("<h2>Informe al paciente</h2>\n<ul>\n");
        boolean hayRequisitos = false;
        if (!req.preparacionPrevia().isEmpty()) {
            html.append("<li>Preparación: ").append(escapar(req.preparacionPrevia())).append("</li>\n");
            hayRequisitos = true;
        }
        if (req.requiereContraste()) {
            html.append("<li>La prueba usa contraste.</li>\n");
            hayRequisitos = true;
        }
        if (req.requiereConsentimiento()) {
            html.append("<li>Requiere consentimiento informado firmado.</li>\n");
            hayRequisitos = true;
        }
        if (!req.requisitosSeguridad().isEmpty()) {
            html.append("<li>Seguridad: ").append(escapar(req.requisitosSeguridad())).append("</li>\n");
            hayRequisitos = true;
        }
        if (!hayRequisitos) {
            html.append("<li>Sin requisitos especiales.</li>\n");
        }
        return html.append("</ul>\n<p><a href=\"").append(SolicitudesHttp.RUTA_SOLICITUDES)
                .append("\">Nueva solicitud</a></p>\n").append(pie()).toString();
    }
}

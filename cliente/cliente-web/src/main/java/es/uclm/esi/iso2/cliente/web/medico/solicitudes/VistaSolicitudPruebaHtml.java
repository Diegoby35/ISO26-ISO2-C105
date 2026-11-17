package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import java.util.List;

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
     * Formulario de solicitud.
     *
     * @param tipos     tipos de prueba del catálogo
     * @param respuesta respuesta con error del último envío, o null si es la primera vez
     */
    public static String formulario(List<TipoPrueba> tipos, RespuestaSolicitud respuesta) {
        StringBuilder html = new StringBuilder(cabecera("Solicitar prueba diagnóstica"));
        if (respuesta != null && !respuesta.esCorrecta()) {
            String titulo = respuesta.tipoError() == RespuestaSolicitud.TipoError.PERMISOS
                    ? "Sin permisos" : "Revise los datos";
            html.append("<p class=\"error\" role=\"alert\"><strong>").append(titulo).append(":</strong> ")
                    .append(escapar(respuesta.mensaje())).append("</p>\n");
        }
        html.append("<form method=\"post\" action=\"/solicitudes\">\n")
                .append(campo("idMedico", "Médico (identificador del SSO simulado)"))
                .append(campo("idPaciente", "Paciente"))
                .append("<label for=\"codigoTipoPrueba\">Tipo de prueba</label>\n")
                .append("<select id=\"codigoTipoPrueba\" name=\"codigoTipoPrueba\">\n");
        for (TipoPrueba tipo : tipos) {
            html.append("<option value=\"").append(escapar(tipo.codigo())).append("\">")
                    .append(escapar(tipo.nombre())).append(" (").append(tipo.modalidad()).append(")</option>\n");
        }
        html.append("</select>\n")
                .append("<label for=\"indicacionClinica\">Indicación clínica</label>\n")
                .append("<textarea id=\"indicacionClinica\" name=\"indicacionClinica\"></textarea>\n")
                .append("<label for=\"justificacion\">Justificación</label>\n")
                .append("<textarea id=\"justificacion\" name=\"justificacion\"></textarea>\n")
                .append("<fieldset><legend>Prioridad</legend>\n");
        for (Prioridad prioridad : Prioridad.values()) {
            html.append("<label><input type=\"radio\" name=\"prioridad\" value=\"").append(prioridad)
                    .append("\"> ").append(prioridad).append("</label>\n");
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
        return html.append("</ul>\n<p><a href=\"/solicitudes\">Nueva solicitud</a></p>\n").append(pie()).toString();
    }

    static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(texto.length());
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String campo(String nombre, String etiqueta) {
        return "<label for=\"" + nombre + "\">" + etiqueta + "</label>\n"
                + "<input id=\"" + nombre + "\" name=\"" + nombre + "\" type=\"text\">\n";
    }

    private static String cabecera(String titulo) {
        return "<!doctype html>\n<html lang=\"es\">\n<head>\n<meta charset=\"utf-8\">\n"
                + "<title>" + titulo + "</title>\n"
                + "<style>body{font-family:sans-serif;max-width:40rem;margin:2rem auto;padding:0 1rem}"
                + "label,legend{display:block;margin-top:1rem}input,select,textarea{width:100%}"
                + "fieldset label{display:inline;margin-right:1rem}fieldset input{width:auto}"
                + ".error{color:#a00}button{margin-top:1rem}</style>\n"
                + "</head>\n<body>\n<h1>" + titulo + "</h1>\n";
    }

    private static String pie() {
        return "</body>\n</html>\n";
    }
}

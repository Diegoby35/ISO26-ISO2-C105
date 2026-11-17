package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import java.util.List;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/** Vistas HTML del CU23. Todo texto externo se escapa antes de incluirlo en la página. */
public final class VistaPacientesHtml {

    private VistaPacientesHtml() {
    }

    public static String acceso() {
        return cabecera("Gestión de pacientes")
                + "<form method=\"get\" action=\"/pacientes\">\n"
                + campo("idUsuarioAdmin", "Administrativo (identificador del SSO simulado)", "")
                + "<button type=\"submit\">Consultar pacientes</button>\n</form>\n"
                + pie();
    }

    public static String listado(String idUsuarioAdmin, RespuestaPaciente respuesta) {
        StringBuilder html = new StringBuilder(cabecera("Gestión de pacientes"));
        mostrarError(html, respuesta);
        if (respuesta != null && respuesta.esCorrecta()) {
            List<FichaPaciente> pacientes = respuesta.pacientes();
            html.append("<h2>Pacientes</h2>\n");
            if (pacientes.isEmpty()) {
                html.append("<p>No hay pacientes registrados.</p>\n");
            } else {
                html.append("<table><thead><tr><th>Identificador</th><th>Documento</th><th>Nombre</th>")
                        .append("<th>Fecha de nacimiento</th><th>Acción</th></tr></thead><tbody>\n");
                for (FichaPaciente paciente : pacientes) {
                    html.append("<tr><td>").append(escapar(paciente.idPaciente())).append("</td><td>")
                            .append(escapar(paciente.documentoIdentidad())).append("</td><td>")
                            .append(escapar(paciente.nombre() + " " + paciente.apellidos())).append("</td><td>")
                            .append(paciente.fechaNacimiento()).append("</td><td><a href=\"")
                            .append(RUTA_EDITAR).append("?idUsuarioAdmin=").append(escaparAtributo(idUsuarioAdmin))
                            .append("&amp;idPaciente=").append(escaparAtributo(paciente.idPaciente()))
                            .append("\">Modificar</a></td></tr>\n");
                }
                html.append("</tbody></table>\n");
            }
        }
        html.append(formulario(idUsuarioAdmin, null, null, null));
        return html.append(pie()).toString();
    }

    public static String formulario(
            String idUsuarioAdmin,
            FichaPaciente paciente,
            FormularioPaciente valores,
            RespuestaPaciente respuesta) {
        StringBuilder html = new StringBuilder(cabecera(
                paciente == null ? "Dar de alta a un paciente" : "Modificar ficha de paciente"));
        mostrarError(html, respuesta);
        if (respuesta != null && respuesta.esCorrecta() && respuesta.mensaje() != null) {
            html.append("<p role=\"status\">").append(escapar(respuesta.mensaje())).append("</p>\n");
        }

        String documento = valor(paciente == null ? null : paciente.documentoIdentidad(),
                valores == null ? null : valores.documentoIdentidad());
        String nombre = valor(paciente == null ? null : paciente.nombre(), valores == null ? null : valores.nombre());
        String apellidos = valor(paciente == null ? null : paciente.apellidos(),
                valores == null ? null : valores.apellidos());
        String fechaNacimiento = valor(
                paciente == null || paciente.fechaNacimiento() == null ? null : paciente.fechaNacimiento().toString(),
                valores == null ? null : valores.fechaNacimiento());
        String telefono = valor(paciente == null ? null : paciente.telefono(),
                valores == null ? null : valores.telefono());
        String correo = valor(paciente == null ? null : paciente.correo(), valores == null ? null : valores.correo());
        String accion = paciente == null ? RUTA_ALTA : RUTA_MODIFICAR;

        html.append("<form method=\"post\" action=\"").append(accion).append("\">\n")
                .append(campo("idUsuarioAdmin", "Administrativo (identificador del SSO simulado)", idUsuarioAdmin))
                .append(campo("documentoIdentidad", "DNI/NIE", documento))
                .append(campo("nombre", "Nombre", nombre))
                .append(campo("apellidos", "Apellidos", apellidos))
                .append("<label for=\"fechaNacimiento\">Fecha de nacimiento</label>\n")
                .append("<input id=\"fechaNacimiento\" name=\"fechaNacimiento\" type=\"date\" value=\"")
                .append(escaparAtributo(fechaNacimiento)).append("\">\n")
                .append(campo("telefono", "Teléfono (opcional)", telefono))
                .append(campo("correo", "Correo electrónico (opcional)", correo));
        if (paciente != null) {
            html.append("<input type=\"hidden\" name=\"idPaciente\" value=\"")
                    .append(escaparAtributo(paciente.idPaciente())).append("\">\n");
        }
        html.append("<button type=\"submit\">")
                .append(paciente == null ? "Dar de alta" : "Guardar cambios")
                .append("</button>\n</form>\n")
                .append("<p><a href=\"").append(RUTA_PACIENTES).append("?idUsuarioAdmin=")
                .append(escaparAtributo(idUsuarioAdmin)).append("\">Volver al listado</a></p>\n");
        return html.append(pie()).toString();
    }

    public static String confirmacion(String idUsuarioAdmin, RespuestaPaciente respuesta) {
        StringBuilder html = new StringBuilder(cabecera("Ficha de paciente guardada"));
        mostrarError(html, respuesta);
        if (respuesta != null && respuesta.esCorrecta() && respuesta.paciente() != null) {
            FichaPaciente paciente = respuesta.paciente();
            html.append("<p role=\"status\">").append(escapar(respuesta.mensaje())).append("</p>\n")
                    .append("<dl><dt>Identificador</dt><dd>").append(escapar(paciente.idPaciente()))
                    .append("</dd><dt>Documento</dt><dd>").append(escapar(paciente.documentoIdentidad()))
                    .append("</dd><dt>Nombre</dt><dd>")
                    .append(escapar(paciente.nombre() + " " + paciente.apellidos()))
                    .append("</dd><dt>Fecha de nacimiento</dt><dd>").append(paciente.fechaNacimiento())
                    .append("</dd><dt>Teléfono</dt><dd>").append(escapar(paciente.telefono()))
                    .append("</dd><dt>Correo</dt><dd>").append(escapar(paciente.correo()))
                    .append("</dd></dl>\n");
        }
        html.append("<p><a href=\"").append(RUTA_PACIENTES).append("?idUsuarioAdmin=")
                .append(escaparAtributo(idUsuarioAdmin)).append("\">Volver al listado</a></p>\n");
        return html.append(pie()).toString();
    }

    static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String escaparAtributo(String texto) {
        return escapar(texto);
    }

    private static String valor(String principal, String secundario) {
        return principal != null ? principal : secundario;
    }

    private static String campo(String nombre, String etiqueta, String valor) {
        return "<label for=\"" + nombre + "\">" + etiqueta + "</label>\n"
                + "<input id=\"" + nombre + "\" name=\"" + nombre + "\" type=\"text\" value=\""
                + escaparAtributo(valor) + "\">\n";
    }

    private static void mostrarError(StringBuilder html, RespuestaPaciente respuesta) {
        if (respuesta != null && !respuesta.esCorrecta()) {
            String titulo = respuesta.tipoError() == RespuestaPaciente.TipoError.PERMISOS
                    ? "Sin permisos"
                    : respuesta.tipoError() == RespuestaPaciente.TipoError.CONFLICTO
                            ? "No se puede realizar la operación" : "Revise los datos";
            html.append("<p class=\"error\" role=\"alert\"><strong>").append(titulo).append(":</strong> ")
                    .append(escapar(respuesta.mensaje())).append("</p>\n");
        }
    }

    private static String cabecera(String titulo) {
        return "<!doctype html>\n<html lang=\"es\">\n<head>\n<meta charset=\"utf-8\">\n"
                + "<title>" + escapar(titulo) + "</title>\n"
                + "<style>body{font-family:sans-serif;max-width:60rem;margin:2rem auto;padding:0 1rem}"
                + "label{display:block;margin-top:1rem}input{width:100%;box-sizing:border-box}"
                + "table{border-collapse:collapse;width:100%;margin-bottom:2rem}"
                + "th,td{border:1px solid #999;padding:.4rem;text-align:left}"
                + ".error{color:#a00}button{margin-top:1rem}</style>\n</head>\n<body>\n<h1>"
                + escapar(titulo) + "</h1>\n";
    }

    private static String pie() {
        return "</body>\n</html>\n";
    }

    private static final String RUTA_PACIENTES = "/pacientes";
    private static final String RUTA_ALTA = RUTA_PACIENTES + "/alta";
    private static final String RUTA_EDITAR = RUTA_PACIENTES + "/editar";
    private static final String RUTA_MODIFICAR = RUTA_PACIENTES + "/modificar";
}

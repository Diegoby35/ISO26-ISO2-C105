package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.util.List;

import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoListadoPacientes;
import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoPaciente;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Vista del CU23: acceso, listado de pacientes con su buscador, formulario de alta y ficha de un paciente. El
 * listado no muestra los datos de contacto, que solo hacen falta en la ficha (D-05). Todo texto que viene de
 * fuera se escapa.
 */
public final class VistaPacientesHtml {

    private static final String TITULO_LISTADO = "Pacientes";
    private static final String TITULO_ALTA = "Dar de alta a un paciente";
    private static final String TITULO_FICHA = "Ficha del paciente";

    private VistaPacientesHtml() {
    }

    /** Acceso al listado: pide el administrativo (identificador del SSO simulado). */
    public static String acceso() {
        return cabecera(TITULO_LISTADO)
                + "<form method=\"get\" action=\"" + PacientesHttp.RUTA_PACIENTES + "\">\n"
                + campoAdministrativo(null)
                + "<button type=\"submit\">Ver los pacientes</button>\n</form>\n"
                + pie();
    }

    /** Listado de los pacientes que cumplen el filtro, o el error de permisos, que impide verlo. */
    public static String listado(String idAdministrativo, String filtro,
                                 RespuestaPacientes<ResultadoListadoPacientes> respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO_LISTADO));
        if (!respuesta.esCorrecta()) {
            return html.append(mensajeError(respuesta)).append(volverAlAcceso()).append(pie()).toString();
        }
        html.append("<p><a href=\"").append(PacientesHttp.RUTA_ALTA).append("?idAdministrativo=")
                .append(url(idAdministrativo)).append("\">").append(TITULO_ALTA).append("</a></p>\n")
                .append("<form method=\"get\" action=\"").append(PacientesHttp.RUTA_PACIENTES).append("\">\n")
                .append(oculto("idAdministrativo", idAdministrativo)).append('\n')
                .append(campo("filtro", "Buscar por identificador, DNI/NIE o nombre", filtro))
                .append("<button type=\"submit\">Buscar</button>\n</form>\n");
        return html.append(tabla(idAdministrativo, respuesta.resultado().pacientes())).append(pie()).toString();
    }

    /**
     * Formulario de alta.
     *
     * @param rechazo error del alta que se acaba de intentar, o null
     */
    public static String alta(String idAdministrativo, FormularioPaciente formulario,
                              RespuestaPacientes<ResultadoPaciente> rechazo) {
        return cabecera(TITULO_ALTA)
                + (rechazo == null ? "" : mensajeError(rechazo))
                + "<form method=\"post\" action=\"" + PacientesHttp.RUTA_ALTA + "\">\n"
                + campoAdministrativo(idAdministrativo)
                + camposDelPaciente(formulario)
                + "<button type=\"submit\">Dar de alta</button>\n</form>\n"
                + volverAlListado(idAdministrativo) + pie();
    }

    /** Ficha de un paciente, con su formulario relleno para modificarla, o el error que impide verla. */
    public static String ficha(String idAdministrativo, RespuestaPacientes<ResultadoPaciente> respuesta) {
        if (!respuesta.esCorrecta()) {
            return cabecera(TITULO_FICHA) + mensajeError(respuesta) + volverAlListado(idAdministrativo) + pie();
        }
        FichaPaciente ficha = respuesta.resultado().ficha();
        String aviso = respuesta.resultado().aviso();
        return cabecera(TITULO_FICHA)
                + (aviso == null ? "" : aviso(aviso))
                + formularioModificar(idAdministrativo, ficha.idPaciente(), FormularioPaciente.desdeFicha(ficha));
    }

    /** Vuelve al formulario de modificación con el error y con lo que había escrito el administrativo. */
    public static String modificacionRechazada(String idAdministrativo, String idPaciente, FormularioPaciente formulario,
                                               RespuestaPacientes<ResultadoPaciente> rechazo) {
        return cabecera(TITULO_FICHA) + mensajeError(rechazo)
                + formularioModificar(idAdministrativo, idPaciente, formulario);
    }

    /** Enlace al listado de pacientes, para el menú del administrativo. */
    public static String enlacePacientes(String idAdministrativo) {
        return PacientesHttp.RUTA_PACIENTES + "?idAdministrativo=" + url(idAdministrativo);
    }

    /** Enlace a la ficha de un paciente, por si otro caso de uso quiere enlazar con ella. */
    public static String enlaceFicha(String idAdministrativo, String idPaciente) {
        return PacientesHttp.RUTA_FICHA + "?idAdministrativo=" + url(idAdministrativo) + "&amp;idPaciente=" + url(idPaciente);
    }

    private static String tabla(String idAdministrativo, List<FichaPaciente> pacientes) {
        if (pacientes.isEmpty()) {
            return "<p>No hay ningún paciente con esos criterios.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<tr><th>Identificador</th><th>DNI/NIE</th><th>Apellidos</th>")
                .append("<th>Nombre</th><th>Fecha de nacimiento</th><th></th></tr>\n");
        for (FichaPaciente ficha : pacientes) {
            html.append("<tr><td>").append(escapar(ficha.idPaciente()))
                    .append("</td><td>").append(escapar(ficha.documento().valor()))
                    .append("</td><td>").append(escapar(ficha.apellidos()))
                    .append("</td><td>").append(escapar(ficha.nombre()))
                    .append("</td><td>").append(ficha.fechaNacimiento())
                    .append("</td><td><a href=\"").append(enlaceFicha(idAdministrativo, ficha.idPaciente()))
                    .append("\">Modificar</a></td></tr>\n");
        }
        return html.append("</table>\n").toString();
    }

    private static String formularioModificar(String idAdministrativo, String idPaciente, FormularioPaciente formulario) {
        return "<p>Paciente: <strong>" + escapar(idPaciente) + "</strong> (el identificador no cambia)</p>\n"
                + "<form method=\"post\" action=\"" + PacientesHttp.RUTA_FICHA + "\">\n"
                + campoAdministrativo(idAdministrativo)
                + oculto("idPaciente", idPaciente) + "\n"
                + camposDelPaciente(formulario)
                + "<button type=\"submit\">Guardar cambios</button>\n</form>\n"
                + volverAlListado(idAdministrativo) + pie();
    }

    private static String camposDelPaciente(FormularioPaciente formulario) {
        return campo("documento", "DNI/NIE", formulario.documento())
                + campo("nombre", "Nombre", formulario.nombre())
                + campo("apellidos", "Apellidos", formulario.apellidos())
                + campo("fechaNacimiento", "Fecha de nacimiento", "date", formulario.fechaNacimiento())
                + campo("telefono", "Teléfono (opcional)", "tel", formulario.telefono())
                + campo("correo", "Correo electrónico (opcional)", formulario.correo());
    }

    private static String campoAdministrativo(String idAdministrativo) {
        return campo("idAdministrativo", "Administrativo (identificador del SSO simulado)", idAdministrativo);
    }

    private static String volverAlListado(String idAdministrativo) {
        return "<p><a href=\"" + enlacePacientes(idAdministrativo) + "\">Volver a los pacientes</a></p>\n";
    }

    private static String volverAlAcceso() {
        return "<p><a href=\"" + PacientesHttp.RUTA_PACIENTES + "\">Volver al acceso</a></p>\n";
    }

    private static String mensajeError(RespuestaPacientes<?> respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        return error(titulo, respuesta.mensaje());
    }
}

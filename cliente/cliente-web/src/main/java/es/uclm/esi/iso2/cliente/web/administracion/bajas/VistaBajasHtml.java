package es.uclm.esi.iso2.cliente.web.administracion.bajas;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.util.List;

import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoBajaPaciente;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoPacientesActivos;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResumenPaciente;
import es.uclm.esi.iso2.servidor.paciente.BajaPaciente;

/**
 * Vista del CU24: acceso, buscador de pacientes activos, confirmación de la baja con su motivo y resultado. Solo
 * muestra lo necesario para identificar al paciente (D-05). Todo texto que viene de fuera se escapa.
 */
public final class VistaBajasHtml {

    private static final String TITULO = "Dar de baja a un paciente";
    private static final String TITULO_CONFIRMAR = "Confirmar la baja";
    private static final String TITULO_HECHA = "Paciente dado de baja";

    private VistaBajasHtml() {
    }

    /** Acceso: pide el administrativo (identificador del SSO simulado). */
    public static String acceso() {
        return cabecera(TITULO)
                + "<form method=\"get\" action=\"" + BajasHttp.RUTA_BAJAS + "\">\n"
                + campoAdministrativo(null)
                + "<button type=\"submit\">Buscar pacientes</button>\n</form>\n"
                + pie();
    }

    /** Pacientes activos que cumplen el filtro, cada uno con su enlace para pedir la baja, o el error de permisos. */
    public static String listado(String idAdministrativo, String filtro,
                                 RespuestaBajas<ResultadoPacientesActivos> respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            return html.append(mensajeError(respuesta)).append(volverAlAcceso()).append(pie()).toString();
        }
        html.append("<p>La baja no borra la ficha: el paciente deja de salir entre los activos y se conserva su historial.</p>\n")
                .append("<form method=\"get\" action=\"").append(BajasHttp.RUTA_BAJAS).append("\">\n")
                .append(oculto("idAdministrativo", idAdministrativo)).append('\n')
                .append(campo("filtro", "Buscar por identificador, DNI/NIE o nombre", filtro))
                .append("<button type=\"submit\">Buscar</button>\n</form>\n");
        return html.append(tabla(idAdministrativo, respuesta.resultado().pacientes())).append(pie()).toString();
    }

    /**
     * Datos del paciente y formulario para confirmar la baja con su motivo, o el error que impide darlo de baja.
     *
     * @param paciente respuesta de la consulta del paciente
     * @param motivo   motivo que había escrito el administrativo, o null
     * @param rechazo  error de la baja que se acaba de intentar, o null
     */
    public static String confirmacion(String idAdministrativo, RespuestaBajas<ResultadoBajaPaciente> paciente,
                                      String motivo, RespuestaBajas<ResultadoBajaPaciente> rechazo) {
        StringBuilder html = new StringBuilder(cabecera(TITULO_CONFIRMAR));
        if (rechazo != null) {
            html.append(mensajeError(rechazo));
        }
        if (!paciente.esCorrecta()) {
            // Si ya se ha mostrado el error de la baja, no se repite el de la consulta
            if (rechazo == null) {
                html.append(mensajeError(paciente));
            }
            return html.append(volverAlListado(idAdministrativo)).append(pie()).toString();
        }
        ResumenPaciente datos = paciente.resultado().paciente();
        return html.append(datosPaciente(datos))
                .append("<p>¿Seguro que quiere dar de baja a este paciente? Su ficha se conserva, pero dejará de salir ")
                .append("en los listados de pacientes activos.</p>\n")
                .append("<form method=\"post\" action=\"").append(BajasHttp.RUTA_CONFIRMAR).append("\">\n")
                .append(campoAdministrativo(idAdministrativo))
                .append(oculto("idPaciente", datos.idPaciente())).append('\n')
                .append("<label for=\"motivo\">Motivo de la baja (obligatorio, como mucho ")
                .append(BajaPaciente.MAX_MOTIVO).append(" caracteres)</label>\n")
                .append("<textarea id=\"motivo\" name=\"motivo\" rows=\"3\" maxlength=\"").append(BajaPaciente.MAX_MOTIVO)
                .append("\">").append(escapar(motivo)).append("</textarea>\n")
                .append("<button type=\"submit\">Confirmar la baja</button>\n</form>\n")
                .append(volverAlListado(idAdministrativo)).append(pie()).toString();
    }

    /** Resultado de la baja: aviso, paciente, fecha y motivo. */
    public static String bajaHecha(String idAdministrativo, ResultadoBajaPaciente resultado) {
        return cabecera(TITULO_HECHA)
                + aviso(resultado.aviso())
                + datosPaciente(resultado.paciente())
                + "<p>Fecha de la baja: " + resultado.fechaBaja() + "</p>\n"
                + "<p>Motivo: " + escapar(resultado.motivo()) + "</p>\n"
                + volverAlListado(idAdministrativo) + pie();
    }

    /** Enlace al buscador del CU24, para el menú del administrativo. */
    public static String enlaceBajas(String idAdministrativo) {
        return BajasHttp.RUTA_BAJAS + "?idAdministrativo=" + url(idAdministrativo);
    }

    /** Enlace a la confirmación de la baja de un paciente. */
    public static String enlaceConfirmar(String idAdministrativo, String idPaciente) {
        return BajasHttp.RUTA_CONFIRMAR + "?idAdministrativo=" + url(idAdministrativo) + "&amp;idPaciente=" + url(idPaciente);
    }

    private static String tabla(String idAdministrativo, List<ResumenPaciente> pacientes) {
        if (pacientes.isEmpty()) {
            return "<p>No hay ningún paciente activo con esos criterios.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<tr><th>Identificador</th><th>DNI/NIE</th><th>Apellidos</th>")
                .append("<th>Nombre</th><th></th></tr>\n");
        for (ResumenPaciente paciente : pacientes) {
            html.append("<tr><td>").append(escapar(paciente.idPaciente()))
                    .append("</td><td>").append(escapar(paciente.documento()))
                    .append("</td><td>").append(escapar(paciente.apellidos()))
                    .append("</td><td>").append(escapar(paciente.nombre()))
                    .append("</td><td><a href=\"").append(enlaceConfirmar(idAdministrativo, paciente.idPaciente()))
                    .append("\">Dar de baja</a></td></tr>\n");
        }
        return html.append("</table>\n").toString();
    }

    private static String datosPaciente(ResumenPaciente paciente) {
        return "<p>Paciente: <strong>" + escapar(paciente.idPaciente()) + "</strong> · DNI/NIE "
                + escapar(paciente.documento()) + " · " + escapar(paciente.nombre()) + " "
                + escapar(paciente.apellidos()) + "</p>\n";
    }

    private static String campoAdministrativo(String idAdministrativo) {
        return campo("idAdministrativo", "Administrativo (identificador del SSO simulado)", idAdministrativo);
    }

    private static String volverAlListado(String idAdministrativo) {
        return "<p><a href=\"" + enlaceBajas(idAdministrativo) + "\">Volver a los pacientes activos</a></p>\n";
    }

    private static String volverAlAcceso() {
        return "<p><a href=\"" + BajasHttp.RUTA_BAJAS + "\">Volver al acceso</a></p>\n";
    }

    private static String mensajeError(RespuestaBajas<?> respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        return error(titulo, respuesta.mensaje());
    }
}

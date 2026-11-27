package es.uclm.esi.iso2.cliente.web.administrador.configuracion;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.administrador.configuracion.ResultadoConfiguracion;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;

/**
 * Vista del CU32: catálogo de tipos de prueba con su formulario de alta o modificación, y horario de
 * citación con su formulario. Solo muestra lo que trae el resultado del servidor; todo texto que viene de
 * fuera se escapa.
 */
public final class VistaConfiguracionHtml {

    private static final String TITULO = "Configuración de parámetros del sistema";
    private static final Locale ES = Locale.forLanguageTag("es");

    private VistaConfiguracionHtml() {
    }

    /** Acceso al panel: pide el administrador (identificador del SSO simulado). */
    public static String acceso(String idAdministrador) {
        return cabecera(TITULO)
                + "<form method=\"get\" action=\"" + ConfiguracionHttp.RUTA_CONFIGURACION + "\">\n"
                + campo("idAdministrador", "Administrador (identificador del SSO simulado)", idAdministrador)
                + "<button type=\"submit\">Abrir la configuración</button>\n</form>\n"
                + pie();
    }

    /**
     * Panel de configuración.
     *
     * @param configuracion configuración que se muestra (o el error de permisos, que impide verla)
     * @param errorAccion   error de la acción que se acaba de intentar, o null
     * @param tipo          lo que se rellena en el formulario de tipo de prueba; null para dejarlo vacío
     * @param horario       lo que se rellena en el formulario de horario; null para el horario vigente
     */
    public static String panel(String idAdministrador, RespuestaConfiguracion configuracion,
                               RespuestaConfiguracion errorAccion, FormularioTipoPrueba tipo, FormularioHorario horario) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!configuracion.esCorrecta()) {
            return html.append(error(titulo(configuracion), configuracion.mensaje()))
                    .append("<p><a href=\"").append(ConfiguracionHttp.RUTA_CONFIGURACION)
                    .append("\">Volver al acceso</a></p>\n").append(pie()).toString();
        }
        ResultadoConfiguracion resultado = configuracion.resultado();
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(error(titulo(errorAccion), errorAccion.mensaje()));
        } else if (resultado.aviso() != null) {
            html.append(aviso(resultado.aviso()));
        }
        html.append("<p>Los cambios se guardan y se aplican al momento a la solicitud, la citación y la realización ")
                .append("de las pruebas.</p>\n")
                .append(catalogo(idAdministrador, resultado))
                .append(formularioTipo(idAdministrador, tipo == null ? FormularioTipoPrueba.vacio() : tipo))
                .append(horario(idAdministrador, resultado.horario(),
                        horario == null ? FormularioHorario.desdeHorario(resultado.horario()) : horario));
        return html.append(pie()).toString();
    }

    /** Enlace al panel de configuración, para el menú del administrador. */
    public static String enlaceConfiguracion(String idAdministrador) {
        return ConfiguracionHttp.RUTA_CONFIGURACION + "?idAdministrador=" + url(idAdministrador);
    }

    private static String catalogo(String idAdministrador, ResultadoConfiguracion resultado) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Catálogo de tipos de prueba</h2>\n")
                .append("<table>\n<tr><th>Código</th><th>Nombre</th><th>Modalidad</th><th>Preparación previa</th>")
                .append("<th>Contraste</th><th>Consentimiento</th><th>Requisitos de seguridad</th><th></th></tr>\n");
        for (TipoPrueba tipo : resultado.tiposPrueba()) {
            html.append("<tr><td>").append(escapar(tipo.codigo()))
                    .append("</td><td>").append(escapar(tipo.nombre()))
                    .append("</td><td>").append(tipo.modalidad())
                    .append("</td><td>").append(textoOGuion(tipo.requisitos().preparacionPrevia()))
                    .append("</td><td>").append(siNo(tipo.requisitos().requiereContraste()))
                    .append("</td><td>").append(siNo(tipo.requisitos().requiereConsentimiento()))
                    .append("</td><td>").append(textoOGuion(tipo.requisitos().requisitosSeguridad()))
                    .append("</td><td><a href=\"").append(enlaceConfiguracion(idAdministrador))
                    .append("&amp;codigo=").append(url(tipo.codigo())).append("\">Modificar</a></td></tr>\n");
        }
        return html.append("</table>\n</section>\n").toString();
    }

    private static String formularioTipo(String idAdministrador, FormularioTipoPrueba tipo) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Alta o modificación de un tipo de prueba</h2>\n")
                .append("<p>Si el código ya existe, se modifica ese tipo de prueba; si no, se da de alta.</p>\n")
                .append("<form method=\"post\" action=\"").append(ConfiguracionHttp.RUTA_GUARDAR_TIPO).append("\">\n")
                .append(oculto("idAdministrador", idAdministrador)).append('\n')
                .append(campo("codigo", "Código (por ejemplo, RX-TORAX)", tipo.codigo()))
                .append(campo("nombre", "Nombre", tipo.nombre()))
                .append("<label for=\"modalidad\">Modalidad</label>\n<select id=\"modalidad\" name=\"modalidad\">\n")
                .append("<option value=\"\">Elija una modalidad</option>\n");
        for (Modalidad modalidad : Modalidad.values()) {
            html.append("<option value=\"").append(modalidad).append('"')
                    .append(modalidad.name().equals(tipo.modalidad()) ? " selected" : "").append('>')
                    .append(modalidad).append("</option>\n");
        }
        return html.append("</select>\n")
                .append(campo("preparacion", "Preparación previa (opcional)", tipo.preparacion()))
                .append(casilla("contraste", "contraste", tipo.contraste(), "Usa contraste"))
                .append(casilla("consentimiento", "consentimiento", tipo.consentimiento(), "Exige consentimiento informado"))
                .append(campo("seguridad", "Requisitos de seguridad (opcional)", tipo.seguridad()))
                .append("<button type=\"submit\">Guardar tipo de prueba</button>\n</form>\n</section>\n")
                .toString();
    }

    private static String horario(String idAdministrador, HorarioCitacion vigente, FormularioHorario formulario) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Horario de citación</h2>\n")
                .append("<p>Vigente: ").append(dias(vigente)).append(", de ").append(vigente.apertura())
                .append(" a ").append(vigente.cierre()).append(". Se aplica a las citas que se den a partir de ahora; ")
                .append("las ya dadas no cambian.</p>\n")
                .append("<form method=\"post\" action=\"").append(ConfiguracionHttp.RUTA_GUARDAR_HORARIO).append("\">\n")
                .append(oculto("idAdministrador", idAdministrador)).append('\n')
                .append("<fieldset>\n<legend>Días en los que se cita</legend>\n");
        for (DayOfWeek dia : DayOfWeek.values()) {
            String nombre = FormularioHorario.PREFIJO_DIA + dia.name();
            html.append(casilla(nombre, nombre, formulario.dias().contains(dia.name()) ? FormularioTipoPrueba.MARCADA : null,
                    nombreDia(dia)));
        }
        return html.append("</fieldset>\n")
                .append(campo("apertura", "Hora de apertura (primera cita)", "time", formulario.apertura()))
                .append(campo("cierre", "Hora de cierre (ya no se cita)", "time", formulario.cierre()))
                .append("<button type=\"submit\">Guardar horario</button>\n</form>\n</section>\n")
                .toString();
    }

    private static String casilla(String id, String nombre, String valor, String etiqueta) {
        return "<p><input id=\"" + id + "\" name=\"" + nombre + "\" type=\"checkbox\" value=\""
                + FormularioTipoPrueba.MARCADA + "\" style=\"width:auto\""
                + (UtilidadesHttp.estaVacio(valor) ? "" : " checked") + "> <label for=\"" + id
                + "\" style=\"display:inline\">" + etiqueta + "</label></p>\n";
    }

    private static String dias(HorarioCitacion horario) {
        return Arrays.stream(DayOfWeek.values())
                .filter(horario.diasLaborables()::contains)
                .map(VistaConfiguracionHtml::nombreDia)
                .collect(Collectors.joining(", "));
    }

    private static String nombreDia(DayOfWeek dia) {
        return dia.getDisplayName(TextStyle.FULL, ES);
    }

    private static String textoOGuion(String texto) {
        return texto == null || texto.isBlank() ? "-" : escapar(texto);
    }

    private static String siNo(boolean valor) {
        return valor ? "Sí" : "No";
    }

    private static String titulo(RespuestaConfiguracion respuesta) {
        return switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }
}

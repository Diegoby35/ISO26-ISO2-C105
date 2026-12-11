package es.uclm.esi.iso2.cliente.web.administrador.integraciones;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.administrador.integraciones.EstadoIntegracion;
import es.uclm.esi.iso2.servidor.administrador.integraciones.ResultadoIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.AlertaIntegracion;
import es.uclm.esi.iso2.servidor.integracion.ConexionSistema;
import es.uclm.esi.iso2.servidor.integracion.EstadoConexion;
import es.uclm.esi.iso2.servidor.integracion.EstandarIntercambio;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;

/**
 * Vista del CU36: estado de la conexión con cada sistema del hospital, botón para comprobarlas, alertas de fallo
 * y formulario para configurar una conexión. Solo muestra lo que trae el resultado del servidor; todo texto que
 * viene de fuera se escapa.
 */
public final class VistaIntegracionesHtml {

    private static final String TITULO = "Integración con los sistemas hospitalarios";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaIntegracionesHtml() {
    }

    /** Acceso al panel: pide el administrador (identificador del SSO simulado). */
    public static String acceso(String idAdministrador) {
        return cabecera(TITULO)
                + "<form method=\"get\" action=\"" + IntegracionesHttp.RUTA_INTEGRACIONES + "\">\n"
                + campo("idAdministrador", "Administrador (identificador del SSO simulado)", idAdministrador)
                + "<button type=\"submit\">Abrir las integraciones</button>\n</form>\n"
                + pie();
    }

    /**
     * Panel de las integraciones.
     *
     * @param situacion   situación que se muestra (o el error de permisos, que impide verla)
     * @param errorAccion error de la acción que se acaba de intentar, o null
     * @param formulario  lo que se rellena en el formulario de conexión; null para dejarlo vacío
     */
    public static String panel(String idAdministrador, RespuestaIntegraciones situacion,
                               RespuestaIntegraciones errorAccion, FormularioConexion formulario) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!situacion.esCorrecta()) {
            return html.append(error(titulo(situacion), situacion.mensaje()))
                    .append("<p><a href=\"").append(IntegracionesHttp.RUTA_INTEGRACIONES)
                    .append("\">Volver al acceso</a></p>\n").append(pie()).toString();
        }
        ResultadoIntegraciones resultado = situacion.resultado();
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(error(titulo(errorAccion), errorAccion.mensaje()));
        } else if (resultado.aviso() != null) {
            html.append(aviso(resultado.aviso()));
        }
        html.append(avisoSinConexion(resultado.sistemas()))
                .append(sistemas(idAdministrador, resultado.sistemas()))
                .append(alertas(resultado.alertas()))
                .append(formularioConexion(idAdministrador, formulario == null ? FormularioConexion.nuevo(null) : formulario));
        return html.append(pie()).toString();
    }

    /** Enlace al panel de integraciones, para el menú del administrador. */
    public static String enlaceIntegraciones(String idAdministrador) {
        return IntegracionesHttp.RUTA_INTEGRACIONES + "?idAdministrador=" + url(idAdministrador);
    }

    /** Aviso destacado si algún sistema ha perdido la conexión (CA3). */
    private static String avisoSinConexion(List<EstadoIntegracion> sistemas) {
        String caidos = sistemas.stream()
                .filter(s -> s.estado() == EstadoConexion.SIN_CONEXION)
                .map(s -> s.sistema().nombre())
                .collect(Collectors.joining(", "));
        return caidos.isEmpty() ? ""
                : error("Sin conexión con los servicios del hospital", "No responde: " + caidos
                + ". El fallo queda registrado en la auditoría del sistema (CU34).");
    }

    private static String sistemas(String idAdministrador, List<EstadoIntegracion> sistemas) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Sistemas del hospital</h2>\n")
                .append("<table>\n<tr><th>Sistema</th><th>Dirección</th><th>Estándar</th><th>Tiempo de espera</th>")
                .append("<th>Estado</th><th></th></tr>\n");
        for (EstadoIntegracion estado : sistemas) {
            ConexionSistema conexion = estado.conexion();
            html.append("<tr><td>").append(escapar(estado.sistema().nombre()))
                    .append("</td><td>").append(conexion == null ? "-" : escapar(conexion.direccion()))
                    .append("</td><td>").append(conexion == null ? "-" : escapar(conexion.estandar().descripcion()))
                    .append("</td><td>").append(conexion == null ? "-" : conexion.tiempoEsperaSegundos() + " s")
                    .append("</td><td>").append(escapar(estado.estado().descripcion()))
                    .append("</td><td><a href=\"").append(enlaceIntegraciones(idAdministrador))
                    .append("&amp;sistema=").append(estado.sistema().name()).append("\">")
                    .append(conexion == null ? "Configurar" : "Modificar").append("</a></td></tr>\n");
        }
        return html.append("</table>\n")
                .append("<form method=\"post\" action=\"").append(IntegracionesHttp.RUTA_COMPROBAR).append("\">\n")
                .append(oculto("idAdministrador", idAdministrador)).append('\n')
                .append("<button type=\"submit\">Comprobar las conexiones activas</button>\n</form>\n</section>\n")
                .toString();
    }

    private static String alertas(List<AlertaIntegracion> alertas) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Alertas de fallo</h2>\n");
        if (alertas.isEmpty()) {
            return html.append("<p>No se ha perdido la conexión con ningún sistema.</p>\n</section>\n").toString();
        }
        html.append("<table>\n<tr><th>Fecha y hora</th><th>Sistema</th><th>Qué pasó</th></tr>\n");
        for (AlertaIntegracion alerta : alertas) {
            html.append("<tr><td>").append(alerta.fechaHora().format(FECHA_HORA))
                    .append("</td><td>").append(escapar(alerta.sistema().nombre()))
                    .append("</td><td>").append(escapar(alerta.mensaje())).append("</td></tr>\n");
        }
        return html.append("</table>\n</section>\n").toString();
    }

    private static String formularioConexion(String idAdministrador, FormularioConexion formulario) {
        StringBuilder html = new StringBuilder("<section>\n<h2>Configurar una conexión</h2>\n")
                .append("<p>Si el sistema ya tiene conexión, se sustituye. La dirección tiene que ser una URL https. ")
                .append("Estándares de cada sistema: ").append(estandaresPorSistema()).append(".</p>\n")
                .append("<form method=\"post\" action=\"").append(IntegracionesHttp.RUTA_GUARDAR_CONEXION).append("\">\n")
                .append(oculto("idAdministrador", idAdministrador)).append('\n')
                .append("<label for=\"sistema\">Sistema</label>\n<select id=\"sistema\" name=\"sistema\">\n")
                .append("<option value=\"\">Elija un sistema</option>\n");
        for (SistemaHospitalario sistema : SistemaHospitalario.values()) {
            html.append(opcion(sistema.name(), sistema.nombre(), formulario.sistema()));
        }
        html.append("</select>\n")
                .append(campo("direccion", "Dirección (por ejemplo, https://hce.hospital.es/fhir)", "url",
                        formulario.direccion()))
                .append("<label for=\"estandar\">Estándar de intercambio</label>\n")
                .append("<select id=\"estandar\" name=\"estandar\">\n<option value=\"\">Elija un estándar</option>\n");
        for (EstandarIntercambio estandar : EstandarIntercambio.values()) {
            html.append(opcion(estandar.name(), estandar.descripcion(), formulario.estandar()));
        }
        return html.append("</select>\n")
                .append(campo("tiempoEspera", "Tiempo de espera (de 1 a 60 segundos)", "number", formulario.tiempoEspera()))
                .append("<p><input id=\"activa\" name=\"activa\" type=\"checkbox\" value=\"")
                .append(FormularioConexion.MARCADA).append("\" style=\"width:auto\"")
                .append(UtilidadesHttp.estaVacio(formulario.activa()) ? "" : " checked")
                .append("> <label for=\"activa\" style=\"display:inline\">Conexión activa</label></p>\n")
                .append("<button type=\"submit\">Guardar la conexión</button>\n</form>\n</section>\n")
                .toString();
    }

    private static String opcion(String valor, String texto, String elegido) {
        return "<option value=\"" + valor + "\"" + (valor.equals(elegido) ? " selected" : "") + ">"
                + escapar(texto) + "</option>\n";
    }

    private static String estandaresPorSistema() {
        return Arrays.stream(SistemaHospitalario.values())
                .map(s -> escapar(s.nombre()) + " → " + Arrays.stream(EstandarIntercambio.values())
                        .filter(s::admite).map(Enum::name).collect(Collectors.joining(" o ")))
                .collect(Collectors.joining("; "));
    }

    private static String titulo(RespuestaIntegraciones respuesta) {
        return switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
        };
    }
}

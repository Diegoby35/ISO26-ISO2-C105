package es.uclm.esi.iso2.cliente.web.medico.incidencias;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPrueba;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.medico.incidencias.ResultadoIncidencias;

/**
 * Vista del CU21: formulario para abrir la prueba de una cita y detalle de la prueba con sus incidencias y, si el
 * servidor dice que la admite, el formulario para registrar una nueva (D-17, D-35). Todo texto que viene de
 * fuera se escapa antes de insertarlo en la página.
 */
public final class VistaIncidenciasHtml {

    private static final String TITULO = "Incidencias de una prueba";
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Map<TipoIncidencia, String> TIPOS = Map.of(
            TipoIncidencia.TECNICA, "Técnica",
            TipoIncidencia.CLINICA, "Clínica",
            TipoIncidencia.PACIENTE, "Del paciente");
    private static final Map<GravedadIncidencia, String> GRAVEDADES = Map.of(
            GravedadIncidencia.LEVE, "Leve",
            GravedadIncidencia.MODERADA, "Moderada",
            GravedadIncidencia.GRAVE, "Grave",
            GravedadIncidencia.CRITICA, "Crítica");

    private VistaIncidenciasHtml() {
    }

    /** Formulario para abrir la prueba de una cita por su identificador. */
    public static String abrirPrueba(String idMedico, String idCita) {
        return cabecera(TITULO)
                + "<form method=\"get\" action=\"" + IncidenciasHttp.RUTA_INCIDENCIAS + "\">\n"
                + campo("idMedico", "Médico (identificador del SSO simulado)", idMedico)
                + campo("idCita", "Cita de la prueba", idCita)
                + "<button type=\"submit\">Abrir prueba</button>\n</form>\n" + pie();
    }

    /**
     * Detalle de la prueba de una cita con sus incidencias. Si el servidor dice que admite incidencias, incluye
     * el formulario con lo que el médico había escrito; si no, muestra el motivo que da el servidor.
     *
     * @param formulario  lo que escribió el médico (al menos el médico y la cita)
     * @param respuesta   la prueba devuelta por el servidor, o el error si no se pudo abrir
     * @param aviso       mensaje de confirmación tras registrar; null si no hay
     * @param errorAccion error al registrar, para mostrarlo encima del formulario; null si no hay
     */
    public static String detalle(FormularioIncidencia formulario, RespuestaIncidencias respuesta, String aviso,
                                 RespuestaIncidencias errorAccion) {
        if (!respuesta.esCorrecta()) {
            return cabecera(TITULO) + error(respuesta) + volver() + pie();
        }
        ResultadoIncidencias prueba = respuesta.resultado();
        StringBuilder html = new StringBuilder(cabecera("Incidencias de la prueba de la cita " + escapar(prueba.idCita())))
                .append("<p>").append(escapar(prueba.nombreTipoPrueba())).append(" (")
                .append(escapar(prueba.codigoTipoPrueba())).append(") · Citada el ").append(fecha(prueba.fechaHoraCita()))
                .append(" · ").append(escapar(prueba.idSalaOEquipo())).append(" · Cita: ").append(prueba.estadoCita())
                .append(" · Solicitud: ").append(escapar(prueba.idSolicitud())).append("</p>\n");
        if (aviso != null) {
            html.append(aviso(aviso));
        }
        if (errorAccion != null) {
            html.append(error(errorAccion));
        }
        html.append(incidencias(prueba));
        if (prueba.puedeAnadirIncidencia()) {
            html.append(formularioIncidencia(formulario, prueba));
        } else {
            html.append("<p>").append(escapar(prueba.motivoNoAnadir())).append("</p>\n");
        }
        return html.append(volver()).append(pie()).toString();
    }

    /** Enlace a la prueba de una cita, para el menú o para que otros casos de uso puedan abrirla. */
    public static String enlacePrueba(String idMedico, String idCita) {
        return IncidenciasHttp.RUTA_INCIDENCIAS + "?idMedico=" + url(idMedico) + "&amp;idCita=" + url(idCita);
    }

    private static String incidencias(ResultadoIncidencias prueba) {
        if (prueba.incidencias().isEmpty()) {
            return "<h2>Incidencias registradas</h2>\n<p>Esta prueba no tiene incidencias registradas.</p>\n";
        }
        StringBuilder html = new StringBuilder("<h2>Incidencias registradas</h2>\n<table>\n<thead><tr>"
                + "<th>Registrada</th><th>Autor</th><th>Tipo</th><th>Gravedad</th><th>Descripción</th></tr></thead>\n<tbody>\n");
        for (IncidenciaPrueba incidencia : prueba.incidencias()) {
            html.append("<tr><td>").append(fecha(incidencia.fechaRegistro())).append("</td><td>")
                    .append(escapar(incidencia.idMedico())).append("</td><td>").append(TIPOS.get(incidencia.tipo()))
                    .append("</td><td>").append(GRAVEDADES.get(incidencia.gravedad())).append("</td><td>")
                    .append(escapar(incidencia.descripcion())).append("</td></tr>\n");
        }
        return html.append("</tbody>\n</table>\n").toString();
    }

    private static String formularioIncidencia(FormularioIncidencia formulario, ResultadoIncidencias prueba) {
        StringBuilder html = new StringBuilder("<h2>Registrar una incidencia</h2>\n<form method=\"post\" action=\"")
                .append(IncidenciasHttp.RUTA_REGISTRAR).append("\">\n")
                .append(oculto("idMedico", formulario.idMedico())).append(oculto("idCita", prueba.idCita()))
                .append(oculto("claveEnvio", prueba.claveEnvio())).append('\n')
                .append("<label for=\"tipo\">Tipo</label>\n<select id=\"tipo\" name=\"tipo\">\n")
                .append(opcionVacia());
        for (TipoIncidencia tipo : TipoIncidencia.values()) {
            html.append(opcion(tipo.name(), TIPOS.get(tipo), formulario.tipo()));
        }
        html.append("</select>\n<label for=\"gravedad\">Gravedad</label>\n<select id=\"gravedad\" name=\"gravedad\">\n")
                .append(opcionVacia());
        for (GravedadIncidencia gravedad : GravedadIncidencia.values()) {
            html.append(opcion(gravedad.name(), GRAVEDADES.get(gravedad), formulario.gravedad()));
        }
        return html.append("</select>\n<label for=\"descripcion\">Descripción</label>\n")
                .append("<textarea id=\"descripcion\" name=\"descripcion\" rows=\"4\">")
                .append(escapar(formulario.descripcion())).append("</textarea>\n")
                .append("<button type=\"submit\">Registrar incidencia</button>\n</form>\n").toString();
    }

    private static String opcionVacia() {
        return "<option value=\"\">(elija una opción)</option>\n";
    }

    private static String opcion(String valor, String texto, String elegido) {
        return "<option value=\"" + valor + "\"" + (valor.equals(elegido) ? " selected" : "") + ">" + texto
                + "</option>\n";
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora.format(FORMATO);
    }

    private static String volver() {
        return "<p><a href=\"" + IncidenciasHttp.RUTA_INCIDENCIAS + "\">Abrir otra prueba</a></p>\n";
    }

    private static String error(RespuestaIncidencias respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        return PaginaHtml.error(titulo, respuesta.mensaje());
    }
}

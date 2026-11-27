package es.uclm.esi.iso2.cliente.web.medico.realizacion;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.medico.realizacion.ResultadoRealizacion;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;

/**
 * Vista del CU20: formulario para abrir una cita de prueba y detalle de la cita con el formulario de
 * realización. Las casillas de preparación y consentimiento solo aparecen si el servidor dice que el tipo de
 * prueba las exige (D-17, D-20). Todo texto que viene de fuera se escapa antes de insertarlo en la página.
 */
public final class VistaRealizacionHtml {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaRealizacionHtml() {
    }

    /** Formulario para abrir una cita de prueba por su identificador. */
    public static String abrirCita(String idMedico, String idCita) {
        return cabecera("Registrar la realización de una prueba")
                + "<form method=\"get\" action=\"" + RealizacionHttp.RUTA_REALIZACION + "\">\n"
                + campo("idMedico", "Médico (identificador del SSO simulado)", idMedico)
                + campo("idCita", "Cita de la prueba", idCita)
                + "<button type=\"submit\">Abrir cita</button>\n</form>\n" + pie();
    }

    /**
     * Detalle de una cita de prueba. Si todavía se puede registrar, incluye el formulario de realización con
     * lo que el médico había escrito; si ya está realizada, muestra lo registrado.
     *
     * @param formulario  lo que escribió el médico (al menos el médico y la cita)
     * @param respuesta   la cita devuelta por el servidor, o el error si no se pudo abrir
     * @param aviso       mensaje de confirmación tras registrar; null si no hay
     * @param errorAccion error al registrar, para mostrarlo encima del formulario; null si no hay
     */
    public static String detalle(FormularioRealizacion formulario, RespuestaRealizacion respuesta, String aviso,
                                 RespuestaRealizacion errorAccion) {
        if (!respuesta.esCorrecta()) {
            return cabecera("Registrar la realización de una prueba") + error(respuesta) + volver() + pie();
        }
        ResultadoRealizacion cita = respuesta.resultado();
        StringBuilder html = new StringBuilder(cabecera("Prueba de la cita " + escapar(cita.idCita())))
                .append("<p>").append(escapar(cita.nombreTipoPrueba())).append(" (")
                .append(escapar(cita.codigoTipoPrueba())).append(") · Citada el ").append(fecha(cita.fechaHoraCita()))
                .append(" · ").append(escapar(cita.idSalaOEquipo())).append(" · Cita: ").append(cita.estadoCita())
                .append(" · Solicitud: ").append(cita.estadoSolicitud()).append("</p>\n");
        if (aviso != null) {
            html.append(aviso(aviso));
        }
        if (errorAccion != null) {
            html.append(error(errorAccion));
        }
        if (cita.realizacion() != null) {
            html.append(realizacion(cita.realizacion()));
        } else if (cita.registrable()) {
            html.append(formularioRealizacion(formulario, cita));
        } else {
            html.append("<p>No se puede registrar la realización de una cita en estado ")
                    .append(cita.estadoCita()).append(".</p>\n");
        }
        return html.append(volver()).append(pie()).toString();
    }

    /** Enlace a una cita de prueba, para que otros casos de uso puedan abrirla. */
    public static String enlaceCita(String idMedico, String idCita) {
        return RealizacionHttp.RUTA_REALIZACION + "?idMedico=" + url(idMedico) + "&amp;idCita=" + url(idCita);
    }

    private static String formularioRealizacion(FormularioRealizacion formulario, ResultadoRealizacion cita) {
        StringBuilder html = new StringBuilder("<form method=\"post\" action=\"")
                .append(RealizacionHttp.RUTA_REGISTRAR).append("\">\n")
                .append(oculto("idMedico", formulario.idMedico())).append(oculto("idCita", cita.idCita())).append('\n')
                .append(campo("fechaHora", "Fecha y hora de realización", "datetime-local", formulario.fechaHora()))
                .append("<label for=\"observaciones\">Observaciones e incidencias (opcional)</label>\n")
                .append("<textarea id=\"observaciones\" name=\"observaciones\" rows=\"4\">")
                .append(escapar(formulario.observaciones())).append("</textarea>\n");
        if (cita.requierePreparacion()) {
            html.append(casilla("preparacion", formulario.preparacion(),
                    "Confirmo la preparación previa del paciente: " + escapar(cita.preparacionPrevia())));
        }
        if (cita.requiereConsentimiento()) {
            html.append(casilla("consentimiento", formulario.consentimiento(),
                    "Confirmo que el paciente ha firmado el consentimiento informado"));
        }
        return html.append("<button type=\"submit\">Registrar realización</button>\n</form>\n").toString();
    }

    private static String casilla(String nombre, String valor, String etiqueta) {
        return "<p><input id=\"" + nombre + "\" name=\"" + nombre + "\" type=\"checkbox\" value=\"si\" style=\"width:auto\""
                + (UtilidadesHttp.estaVacio(valor) ? "" : " checked") + "> <label for=\"" + nombre
                + "\" style=\"display:inline\">" + etiqueta + "</label></p>\n";
    }

    private static String realizacion(RegistroRealizacion registro) {
        return "<h2>Realización registrada</h2>\n<ul>\n<li>Fecha y hora: " + fecha(registro.fechaHora()) + "</li>\n"
                + "<li>Registrada por: " + escapar(registro.idMedico()) + "</li>\n"
                + "<li>Observaciones: " + (registro.observaciones() == null ? "ninguna" : escapar(registro.observaciones()))
                + "</li>\n<li>Preparación confirmada: " + siNo(registro.preparacionConfirmada())
                + " · Consentimiento confirmado: " + siNo(registro.consentimientoConfirmado()) + "</li>\n</ul>\n";
    }

    private static String siNo(boolean valor) {
        return valor ? "sí" : "no";
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora.format(FORMATO);
    }

    private static String volver() {
        return "<p><a href=\"" + RealizacionHttp.RUTA_REALIZACION + "\">Abrir otra cita</a></p>\n";
    }

    private static String error(RespuestaRealizacion respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        return PaginaHtml.error(titulo, respuesta.mensaje());
    }
}

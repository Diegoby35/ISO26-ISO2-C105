package es.uclm.esi.iso2.cliente.web.medico.informes;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.medico.informes.ResultadoInforme;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;

/**
 * Vista del CU18: formulario para abrir una prueba, detalle de la prueba con el formulario del informe y sus
 * versiones firmadas, y confirmación de la firma. Qué se puede hacer (escribir, crear una nueva versión o
 * nada, si otro médico tiene un borrador) lo dice el resultado del servidor, no la vista (D-17, D-23). Todo
 * texto que viene de fuera se escapa.
 */
public final class VistaInformesHtml {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaInformesHtml() {
    }

    /** Formulario para abrir una prueba realizada por la cita. */
    public static String abrirPrueba(String idMedico, String idCita) {
        return cabecera("Crear el informe de una prueba")
                + "<form method=\"get\" action=\"" + InformesHttp.RUTA_INFORMES + "\">\n"
                + campo("idMedico", "Médico (identificador del SSO simulado)", idMedico)
                + campo("idCita", "Cita de la prueba realizada", idCita)
                + "<button type=\"submit\">Abrir prueba</button>\n</form>\n" + pie();
    }

    /**
     * Detalle de una prueba realizada. Si el informe se puede escribir, incluye el formulario con lo que el
     * médico había escrito o, si no envió nada, con el borrador guardado; si está firmado, ofrece crear una
     * nueva versión. Debajo, las versiones firmadas, de la más reciente a la más antigua.
     *
     * @param formulario  lo que escribió el médico (al menos el médico y la cita)
     * @param respuesta   la prueba devuelta por el servidor, o el error si no se pudo abrir
     * @param aviso       mensaje de confirmación tras una acción; null si no hay
     * @param errorAccion error de la última acción, para mostrarlo encima del formulario; null si no hay
     */
    public static String detalle(FormularioInforme formulario, RespuestaInforme respuesta, String aviso,
                                 RespuestaInforme errorAccion) {
        if (!respuesta.esCorrecta()) {
            return cabecera("Crear el informe de una prueba") + error(respuesta) + volver() + pie();
        }
        ResultadoInforme prueba = respuesta.resultado();
        StringBuilder html = new StringBuilder(cabecera("Informe de la prueba " + escapar(prueba.idCita())))
                .append(datosPrueba(prueba));
        if (aviso != null) {
            html.append(aviso(aviso));
        }
        if (errorAccion != null) {
            html.append(error(errorAccion));
        }
        if (prueba.editable()) {
            html.append(formularioInforme(formulario, prueba));
        } else if (prueba.versionable()) {
            html.append(nuevaVersion(formulario, prueba));
        } else {
            html.append("<p>El médico ").append(escapar(prueba.autorBorradorAjeno()))
                    .append(" está redactando un borrador de este informe. Solo él puede verlo, modificarlo o ")
                    .append("firmarlo; aquí se muestra el informe vigente, si lo hay.</p>\n");
        }
        return html.append(versionesFirmadas(prueba.versiones())).append(volver()).append(pie()).toString();
    }

    /** Pide confirmar la firma del borrador recién guardado, mostrando lo que se va a firmar. */
    public static String confirmarFirma(String idMedico, RespuestaInforme respuesta) {
        ResultadoInforme prueba = respuesta.resultado();
        Informe borrador = prueba.actual();
        return cabecera("Confirmar la firma del informe de la prueba " + escapar(prueba.idCita()))
                + "<p><strong>Una vez firmado, el informe queda cerrado y no se puede modificar.</strong> "
                + "Solo se podrá corregir creando una nueva versión.</p>\n"
                + contenido(borrador)
                + "<form method=\"post\" action=\"" + InformesHttp.RUTA_FIRMAR + "\">\n"
                + oculto("idMedico", idMedico) + oculto("idCita", prueba.idCita()) + "\n"
                + "<button type=\"submit\">Confirmar firma</button>\n</form>\n"
                + "<p><a href=\"" + enlacePrueba(idMedico, prueba.idCita()) + "\">Volver sin firmar</a></p>\n" + pie();
    }

    /** Enlace a una prueba, para que el menú u otros casos de uso puedan abrirla. */
    public static String enlacePrueba(String idMedico, String idCita) {
        return InformesHttp.RUTA_INFORMES + "?idMedico=" + url(idMedico) + "&amp;idCita=" + url(idCita);
    }

    private static String datosPrueba(ResultadoInforme prueba) {
        RegistroRealizacion realizacion = prueba.realizacion();
        return "<p>" + escapar(prueba.nombreTipoPrueba()) + " (" + escapar(prueba.codigoTipoPrueba()) + ") · Paciente "
                + escapar(prueba.idPaciente()) + " · Citada el " + fecha(prueba.fechaHoraCita()) + " · Solicitud: "
                + prueba.estadoSolicitud() + "</p>\n"
                + "<p>Realizada el " + fecha(realizacion.fechaHora()) + " por " + escapar(realizacion.idMedico())
                + " · Observaciones: " + (realizacion.observaciones() == null ? "ninguna"
                        : escapar(realizacion.observaciones())) + "</p>\n";
    }

    private static String formularioInforme(FormularioInforme formulario, ResultadoInforme prueba) {
        Informe borrador = prueba.actual();
        boolean usarBorrador = formulario.sinContenido() && borrador != null;
        String titulo = borrador == null ? "Nuevo informe" : "Borrador (versión " + borrador.version() + ")";
        return "<h2>" + titulo + "</h2>\n<form method=\"post\" action=\"" + InformesHttp.RUTA_GUARDAR + "\">\n"
                + oculto("idMedico", formulario.idMedico()) + oculto("idCita", prueba.idCita()) + "\n"
                + apartado("hallazgos", "Hallazgos", usarBorrador ? borrador.hallazgos() : formulario.hallazgos())
                + apartado("conclusion", "Conclusión", usarBorrador ? borrador.conclusion() : formulario.conclusion())
                + apartado("recomendaciones", "Recomendaciones",
                        usarBorrador ? borrador.recomendaciones() : formulario.recomendaciones())
                + "<p>Puede guardar el borrador incompleto; para firmarlo hacen falta los tres apartados.</p>\n"
                + "<button type=\"submit\" name=\"accion\" value=\"borrador\">Guardar borrador</button>\n"
                + "<button type=\"submit\" name=\"accion\" value=\"" + InformesHttp.ACCION_FIRMAR
                + "\">Guardar y firmar…</button>\n</form>\n";
    }

    private static String apartado(String nombre, String etiqueta, String valor) {
        return "<label for=\"" + nombre + "\">" + etiqueta + "</label>\n<textarea id=\"" + nombre + "\" name=\""
                + nombre + "\" rows=\"4\">" + escapar(valor) + "</textarea>\n";
    }

    private static String nuevaVersion(FormularioInforme formulario, ResultadoInforme prueba) {
        return "<p>El informe está firmado y cerrado: no se puede modificar. Para corregirlo, cree una nueva "
                + "versión en borrador; la firmada se conserva sin cambios.</p>\n"
                + "<form method=\"post\" action=\"" + InformesHttp.RUTA_NUEVA_VERSION + "\">\n"
                + oculto("idMedico", formulario.idMedico()) + oculto("idCita", prueba.idCita()) + "\n"
                + "<button type=\"submit\">Crear nueva versión</button>\n</form>\n";
    }

    private static String versionesFirmadas(List<Informe> versiones) {
        StringBuilder html = new StringBuilder();
        for (int i = versiones.size() - 1; i >= 0; i--) {
            Informe informe = versiones.get(i);
            if (informe.firmado()) {
                html.append("<h3>Versión ").append(informe.version()).append(" · firmada el ")
                        .append(fecha(informe.fechaFirma())).append(" por ").append(escapar(informe.idMedico()))
                        .append("</h3>\n").append(contenido(informe));
            }
        }
        return html.isEmpty() ? "" : "<h2>Versiones firmadas</h2>\n" + html;
    }

    private static String contenido(Informe informe) {
        return "<ul>\n<li>Hallazgos: " + texto(informe.hallazgos()) + "</li>\n<li>Conclusión: "
                + texto(informe.conclusion()) + "</li>\n<li>Recomendaciones: " + texto(informe.recomendaciones())
                + "</li>\n</ul>\n";
    }

    private static String texto(String valor) {
        return valor == null ? "(vacío)" : escapar(valor);
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora.format(FORMATO);
    }

    private static String volver() {
        return "<p><a href=\"" + InformesHttp.RUTA_INFORMES + "\">Abrir otra prueba</a></p>\n";
    }

    private static String error(RespuestaInforme respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        return PaginaHtml.error(titulo, respuesta.mensaje());
    }
}

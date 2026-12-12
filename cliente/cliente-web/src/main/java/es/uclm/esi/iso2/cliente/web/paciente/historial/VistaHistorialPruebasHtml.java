package es.uclm.esi.iso2.cliente.web.paciente.historial;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import es.uclm.esi.iso2.cliente.web.paciente.historial.RespuestaHistorialPruebas.TipoError;
import es.uclm.esi.iso2.cliente.web.paciente.seguimiento.VistaPlanSeguimientoHtml;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoDetallePrueba;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoHistorialPruebas;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoPruebaRealizada;

/**
 * HTML del CU07 - Consulta del historial de pruebas realizadas. Todo dato externo pasa por {@code escapar}. Solo
 * muestra lo que trae el resultado del servidor: el paciente no ve borradores, salas, médicos ni observaciones
 * internas porque el servidor no los envía (D-05, D-39).
 */
public final class VistaHistorialPruebasHtml {

    static final String TITULO = "CU07 - Mi historial de pruebas";
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaHistorialPruebasHtml() {
    }

    /** Enlace al historial de un paciente, para el menú o para otros casos de uso. */
    public static String enlaceHistorial(String idPaciente) {
        return HistorialPruebasHttp.RUTA_HISTORIAL_PRUEBAS + "?idPaciente=" + url(idPaciente);
    }

    /** Enlace al detalle de una prueba del paciente. */
    public static String enlacePrueba(String idPaciente, String idCita) {
        return HistorialPruebasHttp.RUTA_PRUEBA + "?idPaciente=" + url(idPaciente) + "&amp;idCita=" + url(idCita);
    }

    /** Formulario de acceso con el paciente (SSO simulado). */
    public static String acceso(String idPaciente) {
        return cabecera(TITULO) + formularioPaciente(idPaciente) + pie();
    }

    /** Pruebas realizadas del paciente, de la más reciente a la más antigua, con un enlace a cada una. */
    public static String historial(String idPaciente, RespuestaHistorialPruebas respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            return html.append(mensajeError(respuesta)).append(formularioPaciente(idPaciente)).append(pie()).toString();
        }
        ResultadoHistorialPruebas historial = respuesta.historial();
        html.append("<p>Paciente: <strong>").append(escapar(historial.idPaciente())).append("</strong></p>\n")
                .append("<h2>Pruebas realizadas</h2>\n")
                .append(tablaPruebas(historial))
                .append("<p>Las pruebas que todavía no se han realizado no aparecen aquí. El resultado de cada "
                        + "prueba se puede ver cuando el médico firma su informe.</p>\n")
                .append("<p><a href=\"").append(VistaPlanSeguimientoHtml.enlacePlan(historial.idPaciente()))
                .append("\">Ver mis pruebas de seguimiento y revisiones periódicas</a></p>\n")
                .append(pie());
        return html.toString();
    }

    /** Detalle de una prueba con su informe vigente, si lo tiene. */
    public static String detalle(String idPaciente, RespuestaHistorialPruebas respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        String volver = "<p><a href=\"" + enlaceHistorial(idPaciente) + "\">Volver a mi historial</a></p>\n";
        if (!respuesta.esCorrecta()) {
            return html.append(mensajeError(respuesta)).append(volver).append(pie()).toString();
        }
        ResultadoDetallePrueba prueba = respuesta.detalle();
        html.append("<h2>").append(escapar(prueba.nombrePrueba())).append("</h2>\n<dl>\n")
                .append(dato("Modalidad", prueba.modalidad() == null ? "No indicada" : nombreModalidad(prueba.modalidad())))
                .append(dato("Realizada el", fecha(prueba.fechaRealizacion())))
                .append(dato("Referencia de la prueba", prueba.idCita()))
                .append("</dl>\n<h2>Resultado</h2>\n");
        if (prueba.informeDisponible()) {
            html.append("<p>Informe firmado el ").append(fecha(prueba.fechaFirma()));
            if (prueba.versionInforme() != null && prueba.versionInforme() > 1) {
                html.append(" (versión ").append(prueba.versionInforme()).append(", corregida)");
            }
            html.append(".</p>\n<dl>\n")
                    .append(dato("Hallazgos", prueba.hallazgos()))
                    .append(dato("Conclusión", prueba.conclusion()))
                    .append(dato("Recomendaciones", prueba.recomendaciones()))
                    .append("</dl>\n");
        } else {
            html.append("<p>Pendiente de informe: el resultado aparecerá aquí cuando el médico lo firme.</p>\n");
        }
        return html.append(volver).append(pie()).toString();
    }

    private static String formularioPaciente(String idPaciente) {
        return "<form method=\"get\" action=\"" + HistorialPruebasHttp.RUTA_HISTORIAL_PRUEBAS + "\">\n"
                + campo("idPaciente", "Paciente (identificador del SSO simulado)", idPaciente)
                + "<button type=\"submit\">Ver mi historial</button>\n</form>\n";
    }

    private static String tablaPruebas(ResultadoHistorialPruebas historial) {
        List<ResultadoPruebaRealizada> pruebas = historial.pruebas();
        if (pruebas.isEmpty()) {
            return "<p>Todavía no tiene pruebas realizadas.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Fecha</th><th>Prueba</th><th>Modalidad</th>"
                + "<th>Resultado</th><th></th></tr></thead>\n<tbody>\n");
        for (ResultadoPruebaRealizada prueba : pruebas) {
            html.append("<tr><td>").append(fecha(prueba.fechaRealizacion()))
                    .append("</td><td>").append(escapar(prueba.nombrePrueba()))
                    .append("</td><td>").append(prueba.modalidad() == null ? "" : escapar(nombreModalidad(prueba.modalidad())))
                    .append("</td><td>").append(prueba.informeDisponible() ? "Informe disponible" : "Pendiente de informe")
                    .append("</td><td><a href=\"").append(enlacePrueba(historial.idPaciente(), prueba.idCita()))
                    .append("\">Ver detalle</a></td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String dato(String etiqueta, String valor) {
        return "<dt>" + etiqueta + "</dt><dd>" + escapar(valor) + "</dd>\n";
    }

    /** Nombre legible de la modalidad que envía el servidor; si es una nueva, se muestra tal cual. */
    static String nombreModalidad(String modalidad) {
        return switch (modalidad) {
            case "RADIOGRAFIA" -> "Radiografía";
            case "ECOGRAFIA" -> "Ecografía";
            case "MAMOGRAFIA" -> "Mamografía";
            case "TAC" -> "TAC";
            case "RESONANCIA" -> "Resonancia magnética";
            default -> modalidad;
        };
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FORMATO);
    }

    private static String mensajeError(RespuestaHistorialPruebas respuesta) {
        return error(tituloError(respuesta.error()), respuesta.mensajeError());
    }

    private static String tituloError(TipoError tipo) {
        return switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
    }
}

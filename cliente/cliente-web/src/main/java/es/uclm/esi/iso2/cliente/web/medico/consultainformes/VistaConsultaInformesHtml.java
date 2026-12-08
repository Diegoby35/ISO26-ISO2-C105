package es.uclm.esi.iso2.cliente.web.medico.consultainformes;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.integracion.pacs.EstudioImagen;
import es.uclm.esi.iso2.servidor.integracion.pacs.SerieImagen;
import es.uclm.esi.iso2.servidor.medico.consultainformes.InformeConsultado;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResultadoImagenes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResumenInforme;

/**
 * Páginas HTML del CU19: búsqueda de informes con filtros, informe vigente abierto y visor del estudio de imagen
 * (simulado mientras no exista el adaptador real del CU36, D-42).
 */
public final class VistaConsultaInformesHtml {

    static final String TITULO_BUSQUEDA = "Consultar informes e imágenes";
    static final String SIN_RESULTADOS = "No hay informes firmados de sus pacientes con estos filtros.";
    static final String AVISO_BAJA = "Paciente dado de baja: su historia se conserva y solo se puede consultar.";
    static final String NOTA_VISOR = "Visor simulado: se muestran los datos del estudio y de sus series que devuelve "
            + "el RIS/PACS. Las imágenes se verán cuando se conecte el PACS real (CU36).";

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaConsultaInformesHtml() {
    }

    /** Enlace a la búsqueda de un médico, sin filtros. */
    public static String enlaceBusqueda(String idMedico) {
        return ConsultaInformesHttp.RUTA_CONSULTA_INFORMES + "?idMedico=" + url(idMedico);
    }

    public static String enlaceInforme(String idMedico, String idCita) {
        return ConsultaInformesHttp.RUTA_INFORME + "?idMedico=" + url(idMedico) + "&amp;idCita=" + url(idCita);
    }

    public static String enlaceImagenes(String idMedico, String idCita) {
        return ConsultaInformesHttp.RUTA_IMAGENES + "?idMedico=" + url(idMedico) + "&amp;idCita=" + url(idCita);
    }

    /**
     * Formulario de búsqueda y, si ya se ha buscado, los resultados o el error.
     *
     * @param formulario lo que escribió el médico (para no perderlo)
     * @param tipos      tipos de prueba del catálogo para el desplegable
     * @param respuesta  resultado de la búsqueda; null si todavía no se ha buscado
     */
    public static String busqueda(FormularioBusqueda formulario, List<TipoPrueba> tipos,
                                  RespuestaConsulta<List<ResumenInforme>> respuesta) {
        StringBuilder html = new StringBuilder(cabecera(TITULO_BUSQUEDA))
                .append("<form method=\"get\" action=\"").append(ConsultaInformesHttp.RUTA_CONSULTA_INFORMES)
                .append("\">\n")
                .append(campo("idMedico", "Médico (identificador del SSO simulado)", formulario.idMedico()))
                .append(campo("idPaciente", "Paciente (opcional)", formulario.idPaciente()))
                .append(campo("desde", "Realizada desde (opcional)", "date", formulario.desde()))
                .append(campo("hasta", "Realizada hasta (opcional)", "date", formulario.hasta()))
                .append(desplegableTipos(tipos, formulario.tipo()))
                .append("<button type=\"submit\">Buscar</button>\n</form>\n");
        if (respuesta != null) {
            html.append(respuesta.esCorrecta() ? tabla(formulario.idMedico(), respuesta.resultado()) : error(respuesta));
        }
        return html.append(pie()).toString();
    }

    /** El informe vigente abierto, con el enlace a sus imágenes. */
    public static String informe(String idMedico, RespuestaConsulta<InformeConsultado> respuesta) {
        if (!respuesta.esCorrecta()) {
            return cabecera("Informe de una prueba") + error(respuesta) + volver(idMedico) + pie();
        }
        InformeConsultado consultado = respuesta.resultado();
        ResumenInforme resumen = consultado.resumen();
        Informe informe = consultado.informe();
        String versiones = consultado.versionesFirmadas() > 1
                ? " Este informe se ha corregido: hay " + consultado.versionesFirmadas()
                        + " versiones firmadas y se muestra la última."
                : "";
        return cabecera("Informe de la prueba " + escapar(resumen.idCita()))
                + datosPrueba(resumen)
                + "<p>Versión vigente " + informe.version() + ", firmada el " + fecha(informe.fechaFirma()) + " por "
                + escapar(informe.idMedico()) + "." + versiones + "</p>\n"
                + "<ul>\n<li>Hallazgos: " + texto(informe.hallazgos()) + "</li>\n<li>Conclusión: "
                + texto(informe.conclusion()) + "</li>\n<li>Recomendaciones: " + texto(informe.recomendaciones())
                + "</li>\n</ul>\n"
                + "<p><a href=\"" + enlaceImagenes(idMedico, resumen.idCita()) + "\">Ver las imágenes de la prueba</a></p>\n"
                + volver(idMedico) + pie();
    }

    /** El estudio de imagen de la prueba, o el aviso de por qué no se puede mostrar. */
    public static String imagenes(String idMedico, RespuestaConsulta<ResultadoImagenes> respuesta) {
        if (!respuesta.esCorrecta()) {
            return cabecera("Imágenes de una prueba") + error(respuesta) + volver(idMedico) + pie();
        }
        ResultadoImagenes resultado = respuesta.resultado();
        ResumenInforme resumen = resultado.resumen();
        StringBuilder html = new StringBuilder(cabecera("Imágenes de la prueba " + escapar(resumen.idCita())))
                .append(datosPrueba(resumen));
        if (resultado.hayEstudio()) {
            html.append(estudio(resultado.estudio()));
        } else {
            html.append(aviso(resultado.aviso()));
        }
        return html.append("<p><a href=\"").append(enlaceInforme(idMedico, resumen.idCita()))
                .append("\">Volver al informe</a></p>\n").append(volver(idMedico)).append(pie()).toString();
    }

    private static String desplegableTipos(List<TipoPrueba> tipos, String elegido) {
        StringBuilder html = new StringBuilder("<label for=\"tipo\">Tipo de prueba</label>\n<select id=\"tipo\" name=\"tipo\">\n")
                .append("<option value=\"\">Todos</option>\n");
        for (TipoPrueba tipo : tipos) {
            html.append("<option value=\"").append(escapar(tipo.codigo())).append('"')
                    .append(tipo.codigo().equals(elegido) ? " selected" : "").append('>')
                    .append(escapar(tipo.nombre())).append("</option>\n");
        }
        return html.append("</select>\n").toString();
    }

    private static String tabla(String idMedico, List<ResumenInforme> informes) {
        if (informes.isEmpty()) {
            return aviso(SIN_RESULTADOS);
        }
        StringBuilder html = new StringBuilder("<p>").append(informes.size())
                .append(informes.size() == 1 ? " informe" : " informes").append(", de la prueba más reciente a la más antigua.</p>\n")
                .append("<table>\n<tr><th>Realizada</th><th>Paciente</th><th>Prueba</th><th>Versión</th>"
                        + "<th>Firmado por</th><th></th></tr>\n");
        for (ResumenInforme informe : informes) {
            html.append("<tr><td>").append(fecha(informe.fechaRealizacion())).append("</td><td>")
                    .append(escapar(informe.idPaciente())).append(informe.pacienteDeBaja() ? " (de baja)" : "")
                    .append("</td><td>").append(escapar(informe.nombreTipoPrueba())).append("</td><td>")
                    .append(informe.version()).append("</td><td>").append(escapar(informe.idMedicoFirma()))
                    .append("</td><td><a href=\"").append(enlaceInforme(idMedico, informe.idCita()))
                    .append("\">Abrir informe</a></td></tr>\n");
        }
        return html.append("</table>\n").toString();
    }

    private static String datosPrueba(ResumenInforme resumen) {
        return "<p>" + escapar(resumen.nombreTipoPrueba()) + " (" + escapar(resumen.codigoTipoPrueba()) + ") · Paciente "
                + escapar(resumen.idPaciente()) + " · Realizada el " + fecha(resumen.fechaRealizacion()) + "</p>\n"
                + (resumen.pacienteDeBaja() ? aviso(AVISO_BAJA) : "");
    }

    private static String estudio(EstudioImagen estudio) {
        StringBuilder html = new StringBuilder("<h2>Estudio ").append(escapar(estudio.uidEstudio())).append("</h2>\n")
                .append("<p>").append(escapar(estudio.descripcion())).append(" · Modalidad ").append(estudio.modalidad())
                .append(" · Adquirido el ").append(fecha(estudio.fechaHora())).append(" · ")
                .append(estudio.numeroImagenes()).append(estudio.numeroImagenes() == 1 ? " imagen" : " imágenes")
                .append("</p>\n<table>\n<tr><th>Serie</th><th>Descripción</th><th>Imágenes</th><th>UID</th></tr>\n");
        for (SerieImagen serie : estudio.series()) {
            html.append("<tr><td>").append(serie.numero()).append("</td><td>").append(escapar(serie.descripcion()))
                    .append("</td><td>").append(serie.numeroImagenes()).append("</td><td>")
                    .append(escapar(serie.uidSerie())).append("</td></tr>\n");
        }
        return html.append("</table>\n<p>").append(NOTA_VISOR).append("</p>\n").toString();
    }

    private static String texto(String valor) {
        return valor == null ? "(vacío)" : escapar(valor);
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FORMATO);
    }

    private static String volver(String idMedico) {
        return "<p><a href=\"" + enlaceBusqueda(idMedico) + "\">Volver a la búsqueda</a></p>\n";
    }

    private static String error(RespuestaConsulta<?> respuesta) {
        String titulo = switch (respuesta.tipoError()) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede mostrar";
        };
        return PaginaHtml.error(titulo, respuesta.mensaje());
    }
}

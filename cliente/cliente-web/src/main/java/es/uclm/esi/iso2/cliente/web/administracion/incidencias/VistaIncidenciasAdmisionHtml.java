package es.uclm.esi.iso2.cliente.web.administracion.incidencias;

import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.aviso;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.cabecera;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.campo;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.error;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.escapar;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.oculto;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.pie;
import static es.uclm.esi.iso2.cliente.web.comun.PaginaHtml.url;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import es.uclm.esi.iso2.cliente.web.administracion.incidencias.RespuestaIncidenciasAdmision.TipoError;
import es.uclm.esi.iso2.servidor.administracion.incidencias.IncidenciaAdmision;
import es.uclm.esi.iso2.servidor.administracion.incidencias.ResultadoBandejaIncidencias;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Páginas HTML del CU08 - Comunicar incidencias (Admisión). Todo dato que viene del usuario o del servidor se
 * escapa. Solo muestra lo que devuelve el servidor (D-17).
 */
public final class VistaIncidenciasAdmisionHtml {

    static final String TITULO = "CU08 - Incidencias comunicadas por los pacientes";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private VistaIncidenciasAdmisionHtml() {
    }

    /** Enlace a la bandeja de un administrativo, para el menú. */
    public static String enlaceBandeja(String idAdministrativo) {
        return IncidenciasAdmisionHttp.RUTA_INCIDENCIAS_ADMISION + "?idAdministrativo=" + url(idAdministrativo);
    }

    /** Formulario de acceso con el administrativo (SSO simulado). */
    public static String acceso() {
        return cabecera(TITULO) + formularioAdministrativo() + pie();
    }

    /**
     * Bandeja de Admisión: las incidencias abiertas, cada una con su formulario para cerrarla, y las cerradas; o el
     * error que impide verlas.
     *
     * @param formulario  incidencia que intentó cerrar y lo que escribió, para volver a mostrarlo si hubo un error
     * @param aviso       mensaje tras cerrar una incidencia, o null
     * @param errorAccion error al cerrarla, o null
     */
    public static String bandeja(String idAdministrativo, RespuestaIncidenciasAdmision respuesta,
                                 FormularioCierre formulario, String aviso, RespuestaIncidenciasAdmision errorAccion) {
        StringBuilder html = new StringBuilder(cabecera(TITULO));
        if (!respuesta.esCorrecta()) {
            html.append(mensajeError(respuesta));
            if (respuesta.error() == TipoError.PERMISOS) {
                return html.append("<p><a href=\"").append(IncidenciasAdmisionHttp.RUTA_INCIDENCIAS_ADMISION)
                        .append("\">Volver al acceso</a></p>\n").append(pie()).toString();
            }
            return html.append(formularioAdministrativo()).append(pie()).toString();
        }
        ResultadoBandejaIncidencias bandeja = respuesta.bandeja();
        if (aviso != null && !aviso.isBlank()) {
            html.append(aviso(aviso));
        }
        if (errorAccion != null && !errorAccion.esCorrecta()) {
            html.append(mensajeError(errorAccion));
        }
        return html.append("<p>Administrativo: <strong>").append(escapar(idAdministrativo)).append("</strong></p>\n")
                .append("<h2>Incidencias abiertas (").append(bandeja.abiertas().size()).append(")</h2>\n")
                .append(tablaAbiertas(idAdministrativo, bandeja.abiertas(), formulario))
                .append("<h2>Incidencias cerradas (").append(bandeja.cerradas().size()).append(")</h2>\n")
                .append(tablaCerradas(bandeja.cerradas()))
                .append(pie()).toString();
    }

    private static String formularioAdministrativo() {
        return "<form method=\"get\" action=\"" + IncidenciasAdmisionHttp.RUTA_INCIDENCIAS_ADMISION + "\">\n"
                + campo("idAdministrativo", "Administrativo (identificador del SSO simulado)", null)
                + "<button type=\"submit\">Ver las incidencias</button>\n</form>\n";
    }

    private static String tablaAbiertas(String idAdministrativo, List<IncidenciaAdmision> abiertas,
                                        FormularioCierre formulario) {
        if (abiertas.isEmpty()) {
            return "<p>No hay incidencias abiertas.</p>\n";
        }
        StringBuilder html = new StringBuilder("<p>De la más antigua a la más reciente. Al cerrarla, el paciente verá "
                + "su respuesta.</p>\n<table>\n<thead><tr><th>Comunicada el</th><th>Paciente</th><th>Cita</th>"
                + "<th>Tipo</th><th>Qué pasó</th><th>Cerrar</th></tr></thead>\n<tbody>\n");
        int fila = 0;
        for (IncidenciaAdmision incidencia : abiertas) {
            fila++;
            String idCampo = "respuesta" + fila;
            String escrita = incidencia.idIncidencia().equals(formulario.idIncidencia().strip())
                    ? formulario.respuesta() : "";
            html.append(filaComun(incidencia))
                    .append("<td><form method=\"post\" action=\"").append(IncidenciasAdmisionHttp.RUTA_CERRAR)
                    .append("\">\n").append(oculto("idAdministrativo", idAdministrativo)).append('\n')
                    .append(oculto("idIncidencia", incidencia.idIncidencia())).append('\n')
                    .append("<label for=\"").append(idCampo).append("\">Respuesta para el paciente</label>\n")
                    .append("<textarea id=\"").append(idCampo).append("\" name=\"respuesta\" rows=\"3\">")
                    .append(escapar(escrita)).append("</textarea>\n")
                    .append("<button type=\"submit\">Cerrar la incidencia</button>\n</form></td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    private static String tablaCerradas(List<IncidenciaAdmision> cerradas) {
        if (cerradas.isEmpty()) {
            return "<p>No hay incidencias cerradas.</p>\n";
        }
        StringBuilder html = new StringBuilder("<table>\n<thead><tr><th>Comunicada el</th><th>Paciente</th>"
                + "<th>Cita</th><th>Tipo</th><th>Qué pasó</th><th>Respuesta</th><th>Cerrada el</th></tr></thead>\n"
                + "<tbody>\n");
        for (IncidenciaAdmision incidencia : cerradas) {
            html.append(filaComun(incidencia))
                    .append("<td>").append(escapar(incidencia.respuesta()))
                    .append("</td><td>").append(fecha(incidencia.cerradaEn())).append(" (")
                    .append(escapar(incidencia.idAdministrativo())).append(")</td></tr>\n");
        }
        return html.append("</tbody></table>\n").toString();
    }

    /** Las cinco primeras celdas, comunes a las dos tablas. */
    private static String filaComun(IncidenciaAdmision incidencia) {
        return "<tr><td>" + fecha(incidencia.comunicadaEn())
                + "</td><td>" + escapar(incidencia.idPaciente())
                + "</td><td>" + cita(incidencia)
                + "</td><td>" + incidencia.tipo().etiqueta()
                + "</td><td>" + escapar(incidencia.descripcion()) + "</td>";
    }

    private static String cita(IncidenciaAdmision incidencia) {
        if (incidencia.fechaHoraCita() == null) {
            return escapar(incidencia.idCita()) + " (no disponible)";
        }
        String tipo = incidencia.tipoCita() == TipoCita.PRUEBA_DIAGNOSTICA ? "Prueba" : "Consulta";
        return escapar(incidencia.idCita()) + ": " + tipo + " del " + fecha(incidencia.fechaHoraCita());
    }

    private static String fecha(LocalDateTime fechaHora) {
        return fechaHora.format(FECHA_HORA);
    }

    private static String mensajeError(RespuestaIncidenciasAdmision respuesta) {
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

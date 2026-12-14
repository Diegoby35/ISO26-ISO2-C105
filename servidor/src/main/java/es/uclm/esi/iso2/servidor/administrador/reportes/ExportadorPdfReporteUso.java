package es.uclm.esi.iso2.servidor.administrador.reportes;

import java.time.format.DateTimeFormatter;

import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.Resumen;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorCasoDeUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorDia;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorTipoUsuario;

/**
 * Genera el reporte de uso en PDF (CU38, CA2), pensado para presentarlo a gerencia: título, periodo, resumen y
 * las tres tablas del reporte en texto con columnas alineadas.
 */
final class ExportadorPdfReporteUso {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DIA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ExportadorPdfReporteUso() {
    }

    static byte[] exportar(ReporteUso r) {
        DocumentoPdfSencillo pdf = new DocumentoPdfSencillo();
        pdf.titulo("Reporte de uso del sistema");
        pdf.texto("Periodo: del " + r.desde().format(DIA) + " al " + r.hasta().format(DIA) + " (" + r.dias()
                + " días)");
        pdf.texto("Tipo de usuario: " + (r.tipoUsuario() == null ? "todos" : r.tipoUsuario().name()));
        pdf.texto("Generado el " + r.generadoEn().format(DIA_HORA));

        Resumen s = r.resumen();
        pdf.apartado("Resumen");
        pdf.texto(fila("Usuarios activos", s.usuariosActivos()));
        pdf.texto(fila("Inicios de sesión", s.iniciosSesion()));
        pdf.texto(fila("Inicios de sesión rechazados", s.iniciosSesionRechazados()));
        pdf.texto(fila("Acciones de administración", s.accionesAdministracion()));
        pdf.texto(fila("Accesos a datos clínicos", s.accesosClinicos()));
        pdf.texto(fila("Operaciones denegadas", s.operacionesDenegadas()));

        pdf.apartado("Uso por tipo de usuario");
        pdf.texto(columnas("Tipo de usuario", "Activos", "Sesiones", "Operaciones", "Denegadas"));
        for (UsoPorTipoUsuario u : r.porTipoUsuario()) {
            pdf.texto(columnas(u.tipoUsuario(), u.usuariosActivos(), u.iniciosSesion(), u.operaciones(),
                    u.operacionesDenegadas()));
        }

        pdf.apartado("Uso por caso de uso");
        if (r.porCasoDeUso().isEmpty()) {
            pdf.texto("Sin operaciones en el periodo.");
        } else {
            pdf.texto(columnas("Caso de uso", "Operaciones", "Denegadas"));
            for (UsoPorCasoDeUso u : r.porCasoDeUso()) {
                pdf.texto(columnas(u.casoDeUso(), u.operaciones(), u.operacionesDenegadas()));
            }
        }

        pdf.apartado("Actividad por día");
        if (r.porDia().isEmpty()) {
            pdf.texto("Sin actividad en el periodo.");
        } else {
            pdf.texto(columnas("Día", "Sesiones", "Operaciones"));
            for (UsoPorDia d : r.porDia()) {
                pdf.texto(columnas(d.fecha().format(DIA), d.iniciosSesion(), d.operaciones()));
            }
        }
        pdf.apartado("Nota");
        pdf.texto("Datos agregados de los registros de actividad (CU34) y de accesos a datos clínicos (CU35).");
        pdf.texto("No incluye identificadores de usuarios ni de pacientes.");
        return pdf.generar();
    }

    private static String fila(String indicador, int valor) {
        return String.format("%-40s %8d", indicador, valor);
    }

    /** Primera columna de 24 caracteres y el resto de 12, alineadas a la derecha. */
    private static String columnas(Object primera, Object... resto) {
        StringBuilder linea = new StringBuilder(String.format("%-24s", primera));
        for (Object valor : resto) {
            linea.append(String.format("%12s", valor));
        }
        return linea.toString();
    }
}

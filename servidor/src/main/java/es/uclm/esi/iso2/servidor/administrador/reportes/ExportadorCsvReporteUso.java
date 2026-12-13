package es.uclm.esi.iso2.servidor.administrador.reportes;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.Resumen;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorCasoDeUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorDia;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorTipoUsuario;

/**
 * Genera el reporte de uso en CSV (CU38, CA2). Usa {@code ;} como separador y UTF-8 con marca de orden de bytes
 * para que la hoja de cálculo en español lo abra bien, como el CSV del CU31. Cada bloque del reporte va con su
 * título y su fila de cabecera.
 */
final class ExportadorCsvReporteUso {

    private static final String SEPARADOR = ";";
    private static final String FIN_LINEA = "\r\n";
    private static final String BOM = "﻿";
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DIA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ExportadorCsvReporteUso() {
    }

    static byte[] exportar(ReporteUso reporte) {
        return (BOM + texto(reporte)).getBytes(StandardCharsets.UTF_8);
    }

    /** El CSV sin la marca de orden de bytes. */
    static String texto(ReporteUso r) {
        StringBuilder csv = new StringBuilder();
        linea(csv, "Reporte de uso del sistema");
        linea(csv, "Periodo", r.desde().format(DIA) + " - " + r.hasta().format(DIA));
        linea(csv, "Días", String.valueOf(r.dias()));
        linea(csv, "Tipo de usuario", r.tipoUsuario() == null ? "Todos" : r.tipoUsuario().name());
        linea(csv, "Generado el", r.generadoEn().format(DIA_HORA));
        csv.append(FIN_LINEA);

        Resumen s = r.resumen();
        linea(csv, "Resumen");
        linea(csv, "Indicador", "Valor");
        linea(csv, "Usuarios activos", String.valueOf(s.usuariosActivos()));
        linea(csv, "Inicios de sesión", String.valueOf(s.iniciosSesion()));
        linea(csv, "Inicios de sesión rechazados", String.valueOf(s.iniciosSesionRechazados()));
        linea(csv, "Acciones de administración", String.valueOf(s.accionesAdministracion()));
        linea(csv, "Accesos a datos clínicos", String.valueOf(s.accesosClinicos()));
        linea(csv, "Operaciones denegadas", String.valueOf(s.operacionesDenegadas()));
        csv.append(FIN_LINEA);

        linea(csv, "Uso por tipo de usuario");
        linea(csv, "Tipo de usuario", "Usuarios activos", "Inicios de sesión", "Operaciones", "Denegadas");
        for (UsoPorTipoUsuario u : r.porTipoUsuario()) {
            linea(csv, u.tipoUsuario(), String.valueOf(u.usuariosActivos()), String.valueOf(u.iniciosSesion()),
                    String.valueOf(u.operaciones()), String.valueOf(u.operacionesDenegadas()));
        }
        csv.append(FIN_LINEA);

        linea(csv, "Uso por caso de uso");
        linea(csv, "Caso de uso", "Operaciones", "Denegadas");
        for (UsoPorCasoDeUso u : r.porCasoDeUso()) {
            linea(csv, u.casoDeUso(), String.valueOf(u.operaciones()), String.valueOf(u.operacionesDenegadas()));
        }
        csv.append(FIN_LINEA);

        linea(csv, "Actividad por día");
        linea(csv, "Día", "Inicios de sesión", "Operaciones");
        for (UsoPorDia d : r.porDia()) {
            linea(csv, d.fecha().format(DIA), String.valueOf(d.iniciosSesion()), String.valueOf(d.operaciones()));
        }
        return csv.toString();
    }

    private static void linea(StringBuilder csv, String... celdas) {
        csv.append(String.join(SEPARADOR, List.of(celdas).stream().map(ExportadorCsvReporteUso::celda).toList()))
                .append(FIN_LINEA);
    }

    /**
     * Entrecomilla la celda si lleva el separador, comillas o saltos de línea, y neutraliza las que empiezan como
     * una fórmula ({@code = + - @}) para que la hoja de cálculo no las ejecute (inyección CSV).
     */
    static String celda(String valor) {
        String v = valor == null ? "" : valor;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        if (v.contains(SEPARADOR) || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}

package es.uclm.esi.iso2.cliente.web.medico.estadisticas;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.EsperaPorPrioridad;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.UsoTipoPrueba;

/**
 * Exporta las estadísticas del CU22 a CSV, con el mismo formato que el informe operativo del CU31: punto y coma
 * como separador, coma decimal y textos entrecomillados cuando hace falta. Solo exporta lo que traen las
 * estadísticas, que no tienen datos de pacientes ni clínicos (D-51).
 */
public final class ExportadorCsvEstadisticasSolicitudes {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DIA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ExportadorCsvEstadisticasSolicitudes() {
    }

    /** Nombre del fichero: estadisticas-solicitudes_AAAA-MM-DD_AAAA-MM-DD.csv. */
    public static String nombreFichero(ResultadoEstadisticasSolicitudes e) {
        return "estadisticas-solicitudes_" + e.desde() + "_" + e.hasta() + ".csv";
    }

    public static String exportar(ResultadoEstadisticasSolicitudes e) {
        StringBuilder csv = new StringBuilder();
        fila(csv, "Estadísticas de solicitudes", "Desde", "Hasta", "Tipo de prueba", "Prioridad", "Calculadas");
        fila(csv, "", e.desde().format(DIA), e.hasta().format(DIA),
                e.codigoTipoPrueba() == null ? "Todos" : e.codigoTipoPrueba(),
                e.prioridad() == null ? "Todas" : VistaEstadisticasSolicitudesHtml.nombre(e.prioridad()),
                e.generadoEn().format(DIA_HORA));
        csv.append('\n');

        var s = e.solicitudes();
        fila(csv, "Solicitudes", "Pendientes", "Citadas", "Realizadas", "Informadas", "Canceladas", "Total");
        fila(csv, "", n(s.pendientes()), n(s.citadas()), n(s.realizadas()), n(s.informadas()), n(s.canceladas()),
                n(s.total()));
        csv.append('\n');

        fila(csv, "Esperas (días)", "Solicitudes", "Citadas", "Media hasta la cita", "Realizadas",
                "Media hasta la realización", "Sin citar", "Media sin citar", "Máxima sin citar");
        for (EsperaPorPrioridad p : e.esperas()) {
            fila(csv, VistaEstadisticasSolicitudesHtml.nombre(p.prioridad()), n(p.solicitudes()), n(p.citadas()),
                    decimal(p.diasMediosHastaCita()), n(p.realizadas()), decimal(p.diasMediosHastaRealizacion()),
                    n(p.sinCitar()), decimal(p.diasMediosSinCitar()), String.valueOf(p.diasMaximosSinCitar()));
        }
        csv.append('\n');

        fila(csv, "Uso de recursos", "Código", "Modalidad", "Solicitadas", "Realizadas", "Canceladas");
        for (UsoTipoPrueba u : e.usoRecursos()) {
            fila(csv, u.nombre(), u.codigoTipoPrueba(), u.modalidad() == null ? "" : u.modalidad().name(),
                    n(u.solicitadas()), n(u.realizadas()), n(u.canceladas()));
        }
        csv.append('\n');

        var a = e.adherencia();
        fila(csv, "Adherencia al seguimiento", "Prescripciones activas", "Revisiones vencidas",
                "Revisiones cumplidas", "Sin cumplir", "% adherencia");
        fila(csv, "", n(a.prescripcionesActivas()), n(a.revisionesVencidas()), n(a.revisionesCumplidas()),
                n(a.revisionesSinCumplir()), decimal(a.porcentajeAdherencia()));
        return csv.toString();
    }

    private static void fila(StringBuilder csv, String... celdas) {
        for (int i = 0; i < celdas.length; i++) {
            if (i > 0) {
                csv.append(';');
            }
            csv.append(celda(celdas[i]));
        }
        csv.append('\n');
    }

    /**
     * Entrecomilla si hace falta y neutraliza fórmulas: un texto que empieza por =, +, - o @ se precede de un
     * apóstrofo para que la hoja de cálculo no lo ejecute (inyección CSV).
     */
    static String celda(String valor) {
        String texto = valor == null ? "" : valor;
        if (!texto.isEmpty() && "=+-@".indexOf(texto.charAt(0)) >= 0) {
            texto = "'" + texto;
        }
        if (texto.contains(";") || texto.contains("\"") || texto.contains("\n") || texto.contains("\r")) {
            texto = "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }

    private static String n(int valor) {
        return String.valueOf(valor);
    }

    private static String decimal(double valor) {
        return String.format(Locale.forLanguageTag("es-ES"), "%.1f", valor);
    }
}

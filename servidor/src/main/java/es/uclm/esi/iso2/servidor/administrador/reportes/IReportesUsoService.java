package es.uclm.esi.iso2.servidor.administrador.reportes;

/**
 * Contrato del CU38 - Reportes de uso del sistema (RF38). El administrador elige un periodo cerrado y,
 * si quiere, un tipo de usuario; el servidor calcula el reporte a partir de los registros históricos de
 * actividad (CU34) y de accesos a datos clínicos (CU35) y lo devuelve o lo genera como fichero CSV o PDF.
 *
 * <p>Es una consulta histórica, separada de la auditoría y las estadísticas en tiempo real (CA3): el periodo
 * termina como muy tarde ayer. El permiso se comprueba antes que los datos.</p>
 */
public interface IReportesUsoService {

    /** Número máximo de días de un reporte (un año, contando un 29 de febrero). */
    int MAX_DIAS_PERIODO = 366;

    /**
     * Calcula el reporte de uso del periodo.
     *
     * @throws SecurityException        si el usuario no es administrador del sistema
     * @throws IllegalArgumentException si faltan las fechas, están al revés, el periodo pasa de
     *                                  {@link #MAX_DIAS_PERIODO} días o no ha terminado (llega a hoy o después)
     */
    ReporteUso generarReporte(String idAdministrador, DatosReporteUso datos);

    /**
     * Calcula el reporte y lo devuelve como fichero en el formato pedido (CA2).
     *
     * @throws SecurityException        si el usuario no es administrador del sistema
     * @throws IllegalArgumentException si los filtros no son válidos o falta el formato
     */
    ArchivoReporte exportarReporte(String idAdministrador, DatosReporteUso datos, FormatoReporte formato);
}

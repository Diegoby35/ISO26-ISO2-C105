package es.uclm.esi.iso2.cliente.web.administracion.informes;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.CargaMedico;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.IncidenciaOperativa;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.OcupacionAgenda;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Exporta el informe operativo del CU31 a CSV (CA3). Usa punto y coma como separador y coma decimal, que es lo
 * que espera una hoja de cálculo en español, y entrecomilla los textos que lo necesitan. Solo exporta lo que
 * trae el informe, que ya no tiene datos de pacientes ni clínicos (D-46).
 */
public final class ExportadorCsvInformeOperativo {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DIA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ExportadorCsvInformeOperativo() {
    }

    /** Nombre del fichero: informe-operativo_AAAA-MM-DD_AAAA-MM-DD.csv. */
    public static String nombreFichero(ResultadoInformeOperativo informe) {
        return "informe-operativo_" + informe.desde() + "_" + informe.hasta() + ".csv";
    }

    public static String exportar(ResultadoInformeOperativo informe) {
        StringBuilder csv = new StringBuilder();
        fila(csv, "Informe operativo", "Desde", "Hasta", "Médico", "Tipo de prueba", "Generado");
        fila(csv, "", informe.desde().format(DIA), informe.hasta().format(DIA), texto(informe.idMedico()),
                texto(informe.codigoTipoPrueba()), informe.generadoEn().format(DIA_HORA));
        csv.append('\n');

        fila(csv, "Citas", "Pendientes", "Atendidas", "Canceladas", "Total", "% cancelación");
        var citas = informe.citas();
        fila(csv, "", n(citas.pendientes()), n(citas.atendidas()), n(citas.canceladas()), n(citas.total()),
                decimal(citas.porcentajeCancelacion()));
        csv.append('\n');

        fila(csv, "Cancelaciones", "Por el paciente", "Por el administrativo", "Sin registro", "Total");
        var cancelaciones = informe.cancelaciones();
        fila(csv, "", n(cancelaciones.porPaciente()), n(cancelaciones.porAdministrativo()),
                n(cancelaciones.sinRegistro()), n(cancelaciones.total()));
        csv.append('\n');

        fila(csv, "Carga por médico", "Consultas pendientes", "Consultas atendidas", "Consultas canceladas",
                "Pruebas realizadas", "Carga");
        for (CargaMedico c : informe.cargaMedicos()) {
            fila(csv, c.idMedico(), n(c.consultasPendientes()), n(c.consultasAtendidas()), n(c.consultasCanceladas()),
                    n(c.pruebasRealizadas()), n(c.carga()));
        }
        csv.append('\n');

        fila(csv, "Ocupación de agendas", "Fecha", "Sala o equipo", "Modalidad", "Médico responsable", "Huecos",
                "Bloqueados", "Ocupados", "Libres", "% ocupación");
        for (OcupacionAgenda o : informe.ocupacion()) {
            fila(csv, o.idAgenda(), o.fecha().format(DIA), o.idSalaOEquipo(), String.valueOf(o.modalidad()),
                    o.idMedicoResponsable(), n(o.huecos()), n(o.bloqueados()), n(o.ocupados()), n(o.libres()),
                    decimal(o.porcentajeOcupacion()));
        }
        csv.append('\n');

        var esperas = informe.esperas();
        fila(csv, "Esperas (situación actual)", "En lista de espera", "Días medios en lista", "Espera máxima (días)",
                "Urgentes", "Preferentes", "Ordinarias", "Solicitudes sin citar", "Días medios sin citar");
        Map<Prioridad, Integer> porPrioridad = esperas.enListaPorPrioridad();
        fila(csv, "", n(esperas.enListaDeEspera()), decimal(esperas.diasMediosEnLista()),
                String.valueOf(esperas.diasMaximosEnLista()), n(porPrioridad.getOrDefault(Prioridad.URGENTE, 0)),
                n(porPrioridad.getOrDefault(Prioridad.PREFERENTE, 0)), n(porPrioridad.getOrDefault(Prioridad.ORDINARIA, 0)),
                n(esperas.solicitudesSinCitar()), decimal(esperas.diasMediosSinCitar()));
        csv.append('\n');

        fila(csv, "Incidencias", "Fecha", "Sala o equipo", "Tipo", "Gravedad");
        for (IncidenciaOperativa i : informe.incidencias()) {
            fila(csv, "", i.fechaRegistro().format(DIA_HORA), texto(i.idSalaOEquipo()), String.valueOf(i.tipo()),
                    String.valueOf(i.gravedad()));
        }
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

    private static String texto(String valor) {
        return valor == null ? "Todos" : valor;
    }

    private static String n(int valor) {
        return String.valueOf(valor);
    }

    private static String decimal(double valor) {
        return String.format(Locale.forLanguageTag("es-ES"), "%.1f", valor);
    }
}

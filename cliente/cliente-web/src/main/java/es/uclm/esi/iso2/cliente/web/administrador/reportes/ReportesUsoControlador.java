package es.uclm.esi.iso2.cliente.web.administrador.reportes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;

import es.uclm.esi.iso2.cliente.web.administrador.reportes.RespuestaReportesUso.TipoError;
import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.administrador.reportes.DatosReporteUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.FormatoReporte;
import es.uclm.esi.iso2.servidor.administrador.reportes.IReportesUsoService;

/**
 * Controlador del CU38 en el cliente web. Solo depende de {@link IReportesUsoService} (D-13): convierte los
 * campos del formulario, calcula las fechas de los periodos rápidos y traduce las excepciones del servidor. Las
 * reglas del periodo (cerrado, en orden, de como mucho un año) y los permisos los comprueba el servidor.
 */
public class ReportesUsoControlador {

    /** Periodos rápidos del formulario (CA1: "último mes, último trimestre"). */
    public enum Periodo {
        /** El mes natural anterior al actual. */
        MES_ANTERIOR("ultimo-mes", "Último mes (mes anterior completo)"),
        /** Los tres meses naturales anteriores al actual. */
        TRIMESTRE_ANTERIOR("ultimo-trimestre", "Último trimestre (los tres meses anteriores completos)"),
        /** Las fechas que escribe el administrador. */
        PERSONALIZADO("personalizado", "Personalizado (elige las fechas)");

        private final String valor;
        private final String etiqueta;

        Periodo(String valor, String etiqueta) {
            this.valor = valor;
            this.etiqueta = etiqueta;
        }

        public String valor() {
            return valor;
        }

        public String etiqueta() {
            return etiqueta;
        }

        /** Periodo del valor del formulario; sin valor o con uno desconocido, personalizado. */
        public static Periodo desde(String valor) {
            for (Periodo p : values()) {
                if (p.valor.equals(valor == null ? null : valor.strip())) {
                    return p;
                }
            }
            return PERSONALIZADO;
        }
    }

    private final IReportesUsoService servicio;
    private final Clock reloj;

    public ReportesUsoControlador(IReportesUsoService servicio, Clock reloj) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de reportes de uso es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    /** Reporte para ver en pantalla. */
    public RespuestaReportesUso generar(String idAdministrador, String periodo, String desde, String hasta,
                                        String tipoUsuario) {
        return ejecutar(idAdministrador, periodo, desde, hasta, tipoUsuario, null, false);
    }

    /** Reporte como fichero CSV o PDF (CA2). */
    public RespuestaReportesUso descargar(String idAdministrador, String periodo, String desde, String hasta,
                                          String tipoUsuario, String formato) {
        return ejecutar(idAdministrador, periodo, desde, hasta, tipoUsuario, formato, true);
    }

    private RespuestaReportesUso ejecutar(String idAdministrador, String periodo, String desde, String hasta,
                                          String tipoUsuario, String formato, boolean descarga) {
        try {
            Rol tipo = aTipoUsuario(tipoUsuario);
            DatosReporteUso datos = datos(Periodo.desde(periodo), desde, hasta, tipo);
            return descarga
                    ? RespuestaReportesUso.conArchivo(servicio.exportarReporte(vacioANull(idAdministrador), datos,
                            aFormato(formato)))
                    : RespuestaReportesUso.conReporte(servicio.generarReporte(vacioANull(idAdministrador), datos));
        } catch (SecurityException e) {
            return RespuestaReportesUso.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaReportesUso.error(TipoError.VALIDACION, e.getMessage());
        }
    }

    /** Fechas del periodo elegido; en el personalizado, las del formulario tal cual (null si no se reconocen). */
    DatosReporteUso datos(Periodo periodo, String desde, String hasta, Rol tipo) {
        YearMonth mesActual = YearMonth.now(reloj);
        return switch (periodo) {
            case MES_ANTERIOR -> new DatosReporteUso(mesActual.minusMonths(1).atDay(1),
                    mesActual.minusMonths(1).atEndOfMonth(), tipo);
            case TRIMESTRE_ANTERIOR -> new DatosReporteUso(mesActual.minusMonths(3).atDay(1),
                    mesActual.minusMonths(1).atEndOfMonth(), tipo);
            case PERSONALIZADO -> new DatosReporteUso(aFecha(desde), aFecha(hasta), tipo);
        };
    }

    /** Tipo de usuario del desplegable; vacío es "todos". */
    private static Rol aTipoUsuario(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Rol.valueOf(texto.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El tipo de usuario '" + texto.strip() + "' no existe.");
        }
    }

    /** Formato del enlace de descarga (csv o pdf); si no se reconoce, el servidor lo rechaza. */
    private static FormatoReporte aFormato(String texto) {
        if (texto == null) {
            return null;
        }
        for (FormatoReporte f : FormatoReporte.values()) {
            if (f.extension().equalsIgnoreCase(texto.strip())) {
                return f;
            }
        }
        return null;
    }

    /** Fecha en formato AAAA-MM-DD (el de un input type="date"); null si no se reconoce. */
    private static LocalDate aFecha(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

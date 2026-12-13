package es.uclm.esi.iso2.cliente.web.administrador.reportes;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administrador.reportes.ArchivoReporte;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso;

/**
 * Lo que el controlador del CU38 devuelve a la vista: el reporte en pantalla, el fichero para descargar o el
 * error del servidor.
 */
public record RespuestaReportesUso(ReporteUso reporte, ArchivoReporte archivo, TipoError error, String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION
    }

    public static RespuestaReportesUso conReporte(ReporteUso reporte) {
        return new RespuestaReportesUso(Objects.requireNonNull(reporte), null, null, null);
    }

    public static RespuestaReportesUso conArchivo(ArchivoReporte archivo) {
        return new RespuestaReportesUso(null, Objects.requireNonNull(archivo), null, null);
    }

    public static RespuestaReportesUso error(TipoError tipo, String mensaje) {
        return new RespuestaReportesUso(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}

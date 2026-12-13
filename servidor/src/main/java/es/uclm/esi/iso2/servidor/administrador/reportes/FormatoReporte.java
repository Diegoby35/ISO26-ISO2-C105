package es.uclm.esi.iso2.servidor.administrador.reportes;

/** Formatos estándar en los que se descarga un reporte de uso (CU38, CA2). */
public enum FormatoReporte {
    CSV("text/csv; charset=utf-8", "csv"),
    PDF("application/pdf", "pdf");

    private final String tipoMime;
    private final String extension;

    FormatoReporte(String tipoMime, String extension) {
        this.tipoMime = tipoMime;
        this.extension = extension;
    }

    public String tipoMime() {
        return tipoMime;
    }

    public String extension() {
        return extension;
    }
}

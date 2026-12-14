package es.uclm.esi.iso2.servidor.administrador.reportes;

import java.util.Arrays;
import java.util.Objects;

/**
 * Fichero de un reporte de uso listo para descargar (CU38, CA2): nombre, tipo MIME y contenido. Copia el
 * contenido al crearlo y al devolverlo, para que nadie lo cambie desde fuera.
 */
public record ArchivoReporte(String nombre, FormatoReporte formato, byte[] contenido) {

    public ArchivoReporte {
        Objects.requireNonNull(nombre, "El nombre del fichero es obligatorio");
        Objects.requireNonNull(formato, "El formato es obligatorio");
        contenido = Objects.requireNonNull(contenido, "El contenido es obligatorio").clone();
    }

    @Override
    public byte[] contenido() {
        return contenido.clone();
    }

    public String tipoMime() {
        return formato.tipoMime();
    }

    @Override
    public boolean equals(Object otro) {
        return otro instanceof ArchivoReporte a && nombre.equals(a.nombre) && formato == a.formato
                && Arrays.equals(contenido, a.contenido);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nombre, formato, Arrays.hashCode(contenido));
    }

    @Override
    public String toString() {
        return "ArchivoReporte[" + nombre + ", " + formato + ", " + contenido.length + " bytes]";
    }
}

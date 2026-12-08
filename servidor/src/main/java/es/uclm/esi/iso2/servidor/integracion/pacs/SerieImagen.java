package es.uclm.esi.iso2.servidor.integracion.pacs;

import java.util.Objects;

/**
 * Serie de imágenes de un estudio (equivale a una serie DICOM).
 *
 * @param uidSerie       identificador único de la serie en el PACS (Series Instance UID)
 * @param numero         número de la serie dentro del estudio, desde 1
 * @param descripcion    descripción de la serie (por ejemplo, la proyección o el plano)
 * @param numeroImagenes número de imágenes de la serie
 */
public record SerieImagen(String uidSerie, int numero, String descripcion, int numeroImagenes) {

    public SerieImagen {
        Objects.requireNonNull(uidSerie, "El UID de la serie es obligatorio");
        if (numero < 1) {
            throw new IllegalArgumentException("El número de la serie empieza en 1");
        }
        if (numeroImagenes < 0) {
            throw new IllegalArgumentException("El número de imágenes no puede ser negativo");
        }
    }
}

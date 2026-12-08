package es.uclm.esi.iso2.servidor.medico.consultainformes;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.integracion.pacs.EstudioImagen;

/**
 * Imágenes de una prueba consultadas desde su informe (CU19). O hay estudio, o hay un aviso que explica por qué no
 * se puede mostrar (el PACS no responde o no tiene el estudio).
 *
 * @param resumen la prueba y su informe vigente
 * @param estudio el estudio de imagen del PACS; null si no se puede mostrar
 * @param aviso   por qué no se muestra el estudio; null si hay estudio
 */
public record ResultadoImagenes(ResumenInforme resumen, EstudioImagen estudio, String aviso) {

    public static final String AVISO_PACS_NO_DISPONIBLE =
            "El sistema de imágenes (RIS/PACS) no está disponible en este momento. Inténtelo de nuevo más tarde.";
    public static final String AVISO_SIN_ESTUDIO = "El PACS no tiene imágenes de esta prueba.";

    public ResultadoImagenes {
        Objects.requireNonNull(resumen);
        if ((estudio == null) == (aviso == null)) {
            throw new IllegalArgumentException("Debe haber o un estudio o un aviso, y no los dos");
        }
    }

    public static ResultadoImagenes conEstudio(ResumenInforme resumen, EstudioImagen estudio) {
        return new ResultadoImagenes(resumen, Objects.requireNonNull(estudio), null);
    }

    public static ResultadoImagenes pacsNoDisponible(ResumenInforme resumen) {
        return new ResultadoImagenes(resumen, null, AVISO_PACS_NO_DISPONIBLE);
    }

    public static ResultadoImagenes sinEstudio(ResumenInforme resumen) {
        return new ResultadoImagenes(resumen, null, AVISO_SIN_ESTUDIO);
    }

    /** Si hay estudio que mostrar. */
    public boolean hayEstudio() {
        return estudio != null;
    }
}

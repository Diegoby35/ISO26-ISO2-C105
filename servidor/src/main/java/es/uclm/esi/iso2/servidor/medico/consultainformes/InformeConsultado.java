package es.uclm.esi.iso2.servidor.medico.consultainformes;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.informe.Informe;

/**
 * Informe vigente de una prueba abierto en el CU19.
 *
 * @param resumen           datos de la prueba y de la versión vigente
 * @param informe           la versión vigente (firmada) con su contenido
 * @param versionesFirmadas cuántas versiones firmadas tiene el informe (más de una si se ha corregido)
 */
public record InformeConsultado(ResumenInforme resumen, Informe informe, int versionesFirmadas) {

    public InformeConsultado {
        Objects.requireNonNull(resumen);
        Objects.requireNonNull(informe);
        if (!informe.firmado()) {
            throw new IllegalArgumentException("En el CU19 solo se muestra un informe firmado");
        }
    }
}

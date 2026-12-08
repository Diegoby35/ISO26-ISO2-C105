package es.uclm.esi.iso2.servidor.medico.consultainformes;

import java.time.LocalDate;

/**
 * Filtro de la búsqueda de informes del CU19. Todos los campos son opcionales; un texto vacío o solo con espacios
 * es lo mismo que no indicarlo.
 *
 * @param idPaciente       paciente (identificador exacto)
 * @param desde            primer día de realización de la prueba, incluido
 * @param hasta            último día de realización de la prueba, incluido
 * @param codigoTipoPrueba código del tipo de prueba en el catálogo
 */
public record FiltroInformes(String idPaciente, LocalDate desde, LocalDate hasta, String codigoTipoPrueba) {

    public FiltroInformes {
        idPaciente = limpiar(idPaciente);
        codigoTipoPrueba = limpiar(codigoTipoPrueba);
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha «desde» no puede ser posterior a la fecha «hasta»");
        }
    }

    /** Sin ningún filtro: todos los informes de los pacientes del médico. */
    public static FiltroInformes ninguno() {
        return new FiltroInformes(null, null, null, null);
    }

    /** Si la fecha está dentro del intervalo (los extremos que falten no limitan). */
    public boolean incluyeFecha(LocalDate fecha) {
        return (desde == null || !fecha.isBefore(desde)) && (hasta == null || !fecha.isAfter(hasta));
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}

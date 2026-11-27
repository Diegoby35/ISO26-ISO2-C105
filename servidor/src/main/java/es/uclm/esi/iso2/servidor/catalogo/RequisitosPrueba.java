package es.uclm.esi.iso2.servidor.catalogo;

/**
 * Requisitos de un tipo de prueba que afectan al paciente y que el médico debe conocer al solicitarla.
 *
 * @param preparacionPrevia      instrucciones de preparación (ayuno, vejiga llena...); vacío si no hay
 * @param requiereContraste      si la prueba usa contraste
 * @param requiereConsentimiento si exige consentimiento informado firmado
 * @param requisitosSeguridad    restricciones de seguridad (marcapasos en RM, embarazo en Rx...); vacío si no hay
 */
public record RequisitosPrueba(
        String preparacionPrevia,
        boolean requiereContraste,
        boolean requiereConsentimiento,
        String requisitosSeguridad) {

    public RequisitosPrueba {
        preparacionPrevia = preparacionPrevia == null ? "" : preparacionPrevia;
        requisitosSeguridad = requisitosSeguridad == null ? "" : requisitosSeguridad;
    }

    /** Prueba sin requisitos especiales. */
    public static RequisitosPrueba ninguno() {
        return new RequisitosPrueba("", false, false, "");
    }
}

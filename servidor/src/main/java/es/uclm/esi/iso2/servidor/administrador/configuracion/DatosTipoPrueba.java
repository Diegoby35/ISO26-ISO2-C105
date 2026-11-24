package es.uclm.esi.iso2.servidor.administrador.configuracion;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Tipo de prueba que el administrador da de alta o modifica (CU32).
 *
 * @param codigo                 identificador del tipo (RX-TORAX...); si ya existe, se modifica ese tipo
 * @param nombre                 nombre que ven médicos y pacientes
 * @param modalidad              modalidad de imagen
 * @param preparacionPrevia      instrucciones para el paciente; opcional
 * @param requiereContraste      si la prueba usa contraste
 * @param requiereConsentimiento si exige consentimiento informado
 * @param requisitosSeguridad    restricciones de seguridad; opcional
 */
public record DatosTipoPrueba(
        String codigo,
        String nombre,
        Modalidad modalidad,
        String preparacionPrevia,
        boolean requiereContraste,
        boolean requiereConsentimiento,
        String requisitosSeguridad) {
}

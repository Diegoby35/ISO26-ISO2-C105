package es.uclm.esi.iso2.servidor.informe;

/**
 * Estados de un informe de prueba (CU18, D-23). Un informe nace en BORRADOR y, al firmarlo, queda cerrado
 * en FIRMADO: ya no se modifica y solo se puede corregir creando una nueva versión.
 */
public enum EstadoInforme {
    BORRADOR,
    FIRMADO
}

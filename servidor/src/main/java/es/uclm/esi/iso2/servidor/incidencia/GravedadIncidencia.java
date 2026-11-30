package es.uclm.esi.iso2.servidor.incidencia;

/**
 * Gravedad de una incidencia de una prueba (CU21, D-35). La RF21 no fija los niveles: se usan los mismos que el
 * enunciado da para la prioridad clínica, para que admisión los interprete igual, pero en un enum propio porque
 * la gravedad de una incidencia no es la prioridad de una solicitud (D-10). Pendiente de validar por el equipo.
 */
public enum GravedadIncidencia {
    URGENTE,
    PREFERENTE,
    ORDINARIA
}

package es.uclm.esi.iso2.servidor.agenda;

/**
 * Estados de una agenda de realización (D-14). Una agenda REALIZADA es la de una jornada que ya se
 * ha llevado a cabo: se conserva para el historial, pero ya no se puede gestionar.
 */
public enum EstadoAgenda {
    DISPONIBLE,
    REALIZADA
}

package es.uclm.esi.iso2.servidor.solicitud;

/** Estados de una solicitud de prueba. Toda solicitud nueva nace PENDIENTE. */
public enum EstadoSolicitud {
    PENDIENTE,
    CITADA,
    REALIZADA,
    INFORMADA,
    CANCELADA
}

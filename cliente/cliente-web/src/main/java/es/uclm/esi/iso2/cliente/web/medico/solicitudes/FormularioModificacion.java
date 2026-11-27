package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoGestionSolicitud;

/**
 * Datos de la modificación tal y como los rellena el médico en el formulario del CU14 (texto sin
 * convertir). El cliente no valida reglas de negocio: eso lo hace el servidor (D-13).
 */
public record FormularioModificacion(
        String idSolicitud,
        String codigoTipoPrueba,
        String indicacionClinica,
        String justificacion,
        String prioridad) {

    /** Formulario relleno con los datos actuales de la solicitud, para empezar a modificarla. */
    public static FormularioModificacion desde(ResultadoGestionSolicitud solicitud) {
        return new FormularioModificacion(solicitud.idSolicitud(), solicitud.codigoTipoPrueba(),
                solicitud.indicacionClinica(), solicitud.justificacion(), solicitud.prioridad().name());
    }
}

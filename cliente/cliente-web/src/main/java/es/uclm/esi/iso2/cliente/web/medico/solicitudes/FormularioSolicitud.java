package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

/**
 * Datos tal y como los rellena el médico en el formulario (texto sin convertir).
 * El cliente no valida reglas de negocio: eso lo hace el servidor (D-13).
 */
public record FormularioSolicitud(
        String idPaciente,
        String codigoTipoPrueba,
        String indicacionClinica,
        String justificacion,
        String prioridad) {
}

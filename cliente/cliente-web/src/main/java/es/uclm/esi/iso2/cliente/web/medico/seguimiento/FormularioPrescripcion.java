package es.uclm.esi.iso2.cliente.web.medico.seguimiento;

/**
 * Datos de la prescripción tal y como los rellena el médico (texto sin convertir). El cliente no valida
 * reglas de negocio: eso lo hace el servidor (D-13).
 */
public record FormularioPrescripcion(
        String idPaciente,
        String codigoTipoPrueba,
        String motivo,
        String observaciones,
        String intervalo,
        String unidad,
        String numeroRevisiones,
        String fechaInicio) {

    /** Formulario vacío, con el paciente ya indicado si se conoce. */
    public static FormularioPrescripcion paraPaciente(String idPaciente) {
        return new FormularioPrescripcion(idPaciente, null, null, null, null, null, null, null);
    }
}

package es.uclm.esi.iso2.cliente.web.administracion.citas;

/**
 * Datos de una cita nueva tal y como los rellena el administrativo en el formulario (texto sin convertir).
 * El cliente no valida reglas de negocio: eso lo hace el servidor (D-13).
 *
 * @param idPaciente    paciente citado
 * @param tipoCita      tipo de cita (CONSULTA o PRUEBA_DIAGNOSTICA)
 * @param idDoctor      médico, obligatorio en las consultas
 * @param idSalaOEquipo sala o equipo, obligatorio en las pruebas diagnósticas
 * @param fechaHora     fecha y hora en formato ISO (aaaa-mm-ddThh:mm), como la envía un campo datetime-local
 *           
 */
public record FormularioCita(
        String idPaciente,
        String tipoCita,
        String idDoctor,
        String idSalaOEquipo,
        String fechaHora,
        String idSolicitud) {

    public FormularioCita(String idPaciente, String tipoCita, String idDoctor,
                          String idSalaOEquipo, String fechaHora) {
        this(idPaciente, tipoCita, idDoctor, idSalaOEquipo, fechaHora, null);
    }
}

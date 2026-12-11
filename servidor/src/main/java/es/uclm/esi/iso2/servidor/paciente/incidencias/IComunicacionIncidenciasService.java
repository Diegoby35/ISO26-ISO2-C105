package es.uclm.esi.iso2.servidor.paciente.incidencias;

/**
 * Contrato del CU08 - Comunicar incidencias, parte del paciente (RF08, D-53). El paciente elige una de sus citas,
 * indica el tipo y la descripción de la incidencia y la envía; queda abierta y se avisa a Admisión. Después puede ver
 * el estado de sus incidencias y la respuesta de Admisión al cerrarlas.
 */
public interface IComunicacionIncidenciasService {

    /**
     * Citas del paciente sobre las que puede comunicar una incidencia y sus incidencias, con un identificador de
     * envío nuevo para el formulario.
     *
     * @throws SecurityException si el usuario no es un paciente
     */
    ResultadoIncidenciasPaciente consultarIncidencias(String idPaciente);

    /**
     * Comunica una incidencia sobre una cita del paciente y avisa a Admisión.
     *
     * @throws SecurityException        si el usuario no es un paciente, o la cita no existe o no es suya
     * @throws IllegalArgumentException si faltan datos o no son válidos
     * @throws IllegalStateException    si el formulario ya se había enviado o no se ha podido avisar a Admisión
     */
    ResultadoIncidenciaPaciente comunicarIncidencia(String idPaciente, DatosIncidenciaPaciente datos);
}

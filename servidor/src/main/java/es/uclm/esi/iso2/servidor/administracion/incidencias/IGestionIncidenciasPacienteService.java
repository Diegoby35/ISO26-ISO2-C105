package es.uclm.esi.iso2.servidor.administracion.incidencias;

/**
 * Contrato del CU08 - Comunicar incidencias, parte de Admisión (RF08, D-53). La issue #42 dice que Admisión es quien
 * recibe las incidencias de los pacientes y que la incidencia mantiene su estado (abierta o cerrada): Admisión ve las
 * abiertas y las cierra con una respuesta para el paciente.
 */
public interface IGestionIncidenciasPacienteService {

    /**
     * Incidencias abiertas (de la más antigua a la más reciente) y cerradas (de la cerrada más recientemente a la más
     * antigua) de todos los pacientes.
     *
     * @throws SecurityException si el usuario no es personal de Admisión
     */
    ResultadoBandejaIncidencias consultarIncidencias(String idAdministrativo);

    /**
     * Cierra una incidencia abierta con una respuesta para el paciente.
     *
     * @throws SecurityException        si el usuario no es personal de Admisión
     * @throws IllegalArgumentException si faltan datos, no son válidos o la incidencia no existe
     * @throws IllegalStateException    si la incidencia ya estaba cerrada
     */
    IncidenciaAdmision cerrarIncidencia(String idAdministrativo, DatosCierreIncidencia datos);
}

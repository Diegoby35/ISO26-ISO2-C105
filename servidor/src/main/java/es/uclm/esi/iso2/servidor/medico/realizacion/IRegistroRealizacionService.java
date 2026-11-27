package es.uclm.esi.iso2.servidor.medico.realizacion;

/**
 * Contrato del servidor para el CU20 - Registro de realización de la prueba (issues #32 y #116).
 *
 * <p>El médico abre una cita de prueba asignada, confirma la preparación y el consentimiento cuando el tipo
 * de prueba los exige e introduce la fecha, la hora y las observaciones de la realización (D-20).
 */
public interface IRegistroRealizacionService {

    /** Longitud máxima de las observaciones. */
    int MAX_OBSERVACIONES = 1000;

    /**
     * Datos de una cita de prueba para registrar su realización, o para ver la ya registrada.
     *
     * @param idMedico médico autenticado que hace la petición
     * @param idCita   cita de la prueba
     * @return la cita con su tipo de prueba, sus requisitos, sus estados y, si existe, su realización
     * @throws SecurityException        si el usuario no es un médico autorizado
     * @throws IllegalArgumentException si falta la cita, no existe o no es de una prueba diagnóstica
     * @throws IllegalStateException    si la cita no está vinculada a una solicitud de prueba válida
     */
    ResultadoRealizacion consultarCita(String idMedico, String idCita);

    /**
     * Registra la realización de la prueba de una cita.
     *
     * @param idMedico médico autenticado que registra la realización
     * @param datos    cita, fecha y hora, observaciones y confirmaciones
     * @return la cita con su nuevo estado (REALIZADA) y la realización registrada
     * @throws SecurityException        si el usuario no es un médico autorizado (se comprueba lo primero)
     * @throws IllegalArgumentException si faltan datos, la fecha es futura o anterior al día de la cita, las
     *                                  observaciones son demasiado largas, la cita no existe o no es de una
     *                                  prueba, o falta confirmar la preparación o el consentimiento exigidos
     * @throws IllegalStateException    si la cita ya está realizada o cancelada, no está vinculada a una
     *                                  solicitud válida o la solicitud está cancelada
     */
    ResultadoRealizacion registrarRealizacion(String idMedico, DatosRealizacion datos);
}

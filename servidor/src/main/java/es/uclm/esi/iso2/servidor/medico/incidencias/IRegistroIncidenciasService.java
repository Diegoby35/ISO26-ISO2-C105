package es.uclm.esi.iso2.servidor.medico.incidencias;

/**
 * Contrato del servidor para el CU21 - Registro de incidencias de la prueba (issues #33 y #118).
 *
 * <p>El médico abre la cita de una prueba, ve sus incidencias y registra una nueva con su tipo, su gravedad y su
 * descripción. El servidor pone la fecha de registro y el autor (D-35).
 */
public interface IRegistroIncidenciasService {

    /** Longitud máxima de la descripción de una incidencia. */
    int MAX_DESCRIPCION = 1000;

    /**
     * Datos de la prueba de una cita y sus incidencias, de la más reciente a la más antigua. Se puede consultar
     * cualquier cita de prueba, también futura o cancelada; el resultado dice si admite incidencias nuevas.
     *
     * @param idMedico médico autenticado que hace la petición
     * @param idCita   cita de la prueba
     * @return la prueba, si admite incidencias (y si no, por qué) y sus incidencias
     * @throws SecurityException        si el usuario no es un médico autorizado (se comprueba lo primero)
     * @throws IllegalArgumentException si falta la cita, no existe o no es de una prueba diagnóstica
     * @throws IllegalStateException    si la cita no está vinculada a una solicitud válida
     */
    ResultadoIncidencias consultarPrueba(String idMedico, String idCita);

    /**
     * Registra una incidencia ocurrida durante la prueba de una cita.
     *
     * @param idMedico médico autenticado que la registra (autor)
     * @param datos    cita, tipo, gravedad y descripción
     * @return la prueba con sus incidencias, ya con la nueva
     * @throws SecurityException        si el usuario no es un médico autorizado (se comprueba lo primero)
     * @throws IllegalArgumentException si faltan datos, la descripción está vacía o es demasiado larga, o la cita
     *                                  no existe o no es de una prueba diagnóstica
     * @throws IllegalStateException    si la cita está cancelada o su hora todavía no ha llegado, o no está
     *                                  vinculada a una solicitud válida
     */
    ResultadoIncidencias registrarIncidencia(String idMedico, DatosIncidencia datos);
}

package es.uclm.esi.iso2.servidor.medico.informes;

/**
 * Contrato del servidor para el CU18 - Creación de informes (issue #35, D-23).
 *
 * <p>El médico redacta los hallazgos, la conclusión y las recomendaciones de una prueba realizada de un
 * paciente a su cargo; puede guardar el informe como borrador o firmarlo. Un informe firmado queda cerrado:
 * no se modifica y solo se corrige creando una nueva versión. Todas las operaciones comprueban, por este
 * orden, que el usuario es un médico autorizado, que la prueba es de un paciente a su cargo, los datos y el
 * estado; si una operación se rechaza, no se modifica nada.
 */
public interface ICreacionInformesService {

    /** Longitud máxima de cada apartado del informe. */
    int MAX_TEXTO = 4000;

    /**
     * La prueba realizada con todas las versiones de su informe.
     *
     * @throws SecurityException        si no es un médico autorizado, o la prueba no existe o su paciente no
     *                                  está a su cargo (el mismo error en los dos casos, D-11)
     * @throws IllegalArgumentException si falta la cita o no es de una prueba diagnóstica
     * @throws IllegalStateException    si la prueba no está realizada o su solicitud no es válida
     */
    ResultadoInforme consultarPrueba(String idMedico, String idCita);

    /**
     * Guarda el contenido como borrador: crea la versión 1 si no hay informe o actualiza el borrador actual.
     * Los apartados pueden estar incompletos.
     *
     * @throws SecurityException        igual que {@link #consultarPrueba}
     * @throws IllegalArgumentException si faltan los datos o un apartado supera {@link #MAX_TEXTO} caracteres
     * @throws IllegalStateException    si la prueba no se puede informar o la versión actual ya está firmada
     */
    ResultadoInforme guardarBorrador(String idMedico, DatosInforme datos);

    /**
     * Firma el borrador actual: queda cerrado y la solicitud pasa a INFORMADA.
     *
     * @throws SecurityException        igual que {@link #consultarPrueba}
     * @throws IllegalArgumentException si al borrador le falta algún apartado
     * @throws IllegalStateException    si no hay borrador que firmar o ya está firmado
     */
    ResultadoInforme firmarInforme(String idMedico, String idCita);

    /**
     * Crea una nueva versión en borrador a partir del informe firmado, con su contenido para corregirlo. El
     * firmado no cambia.
     *
     * @throws SecurityException     igual que {@link #consultarPrueba}
     * @throws IllegalStateException si no hay informe o la versión actual todavía es un borrador
     */
    ResultadoInforme crearNuevaVersion(String idMedico, String idCita);
}

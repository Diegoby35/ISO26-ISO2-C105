package es.uclm.esi.iso2.servidor.paciente.historial;

/**
 * CU07 - Consulta del historial de pruebas realizadas (RF07). El paciente ve las pruebas diagnósticas que se le
 * han realizado, de la más reciente a la más antigua, y puede abrir cada una para ver su resultado: el informe
 * vigente, es decir, la última versión firmada (D-23, D-38).
 *
 * <p>El paciente se identifica con su propio identificador (SSO simulado), así que solo puede consultar sus
 * pruebas. Excepciones estándar: {@link SecurityException} si el usuario no es un paciente o la prueba no es
 * suya, {@link IllegalArgumentException} si faltan datos y {@link IllegalStateException} si la prueba todavía
 * no se ha realizado.</p>
 */
public interface IHistorialPruebasService {

    /**
     * Pruebas realizadas del paciente, de la más reciente a la más antigua.
     *
     * @param idPaciente paciente que consulta (es el usuario de la petición)
     * @return historial del paciente; vacío si no tiene pruebas realizadas
     */
    ResultadoHistorialPruebas consultarHistorial(String idPaciente);

    /**
     * Detalle de una prueba realizada del paciente con su resultado, si ya está informada.
     *
     * @param idPaciente paciente que consulta (es el usuario de la petición)
     * @param idCita     cita de la prueba
     * @return detalle de la prueba y, si existe, su informe vigente
     */
    ResultadoDetallePrueba consultarPrueba(String idPaciente, String idCita);
}

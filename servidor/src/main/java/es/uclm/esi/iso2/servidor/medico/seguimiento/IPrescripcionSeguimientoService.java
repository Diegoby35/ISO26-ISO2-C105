package es.uclm.esi.iso2.servidor.medico.seguimiento;

import java.util.List;

import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;

/** Contrato del servidor para el CU12 - Prescripción de pruebas de seguimiento (D-28). */
public interface IPrescripcionSeguimientoService {

    /**
     * Registra una prescripción de seguimiento con su periodicidad, vinculada al paciente y al médico.
     *
     * @param idMedico médico autenticado que hace la petición
     * @param datos    datos de la prescripción
     * @return la prescripción registrada, ACTIVA, con las próximas fechas previstas
     * @throws SecurityException        si el usuario no es un médico autorizado, o si el paciente no existe
     *                                  o no está a su cargo (el mismo error en los dos casos, D-11)
     * @throws IllegalArgumentException si faltan datos, la periodicidad no es válida, la fecha de inicio es
     *                                  pasada o el tipo de prueba no está en el catálogo
     */
    ResultadoPrescripcion prescribir(String idMedico, DatosPrescripcion datos);

    /**
     * Prescripciones de seguimiento de un paciente a cargo del médico, de la más reciente a la más antigua.
     *
     * @param idMedico   médico autenticado que hace la petición
     * @param idPaciente paciente del que se consultan
     * @return lista, vacía si no tiene ninguna
     * @throws SecurityException        si el usuario no es un médico autorizado o el paciente no está a su cargo
     * @throws IllegalArgumentException si no se indica el paciente
     */
    List<ResultadoPrescripcion> consultarPorPaciente(String idMedico, String idPaciente);

    /** Tipos de prueba del catálogo, para que el médico elija uno en el formulario. */
    List<TipoPrueba> consultarCatalogo();
}

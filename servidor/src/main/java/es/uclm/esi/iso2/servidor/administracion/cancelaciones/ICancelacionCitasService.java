package es.uclm.esi.iso2.servidor.administracion.cancelaciones;

/**
 * Contrato del CU26 - Cancelación de una cita por el personal administrativo (D-32).
 *
 * <p>Errores comunes (sección 3 de la guía): {@link SecurityException} si el usuario no es administrativo (se
 * comprueba antes que nada), {@link IllegalArgumentException} si faltan datos o no son válidos y
 * {@link IllegalStateException} si la cita no se puede cancelar por su estado o porque ya ha pasado.
 */
public interface ICancelacionCitasService {

    /**
     * Citas de un paciente que se pueden cancelar (programadas o reprogramadas y futuras) y sus cancelaciones.
     *
     * @param idAdministrativo usuario administrativo
     * @param idPaciente       paciente consultado, obligatorio
     */
    ResultadoCitasPaciente consultarCitasPaciente(String idAdministrativo, String idPaciente);

    /**
     * Cancela una cita: no se borra (D-12), pasa a {@code CANCELADA}, se guarda el motivo y su hueco queda libre.
     *
     * @param idAdministrativo usuario administrativo
     * @param datos            cita y motivo
     */
    ResultadoCancelacion cancelarCita(String idAdministrativo, DatosCancelacion datos);
}

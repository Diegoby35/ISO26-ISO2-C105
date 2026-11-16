package es.uclm.esi.iso2.servidor.administracion.citas;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Contrato de servicio del caso de uso CU25 / RF025:
 * Creación y reprogramación de citas por parte del personal administrativo.
 *
 * Directrices:
 * - CA1: Variación de campos según el tipo de cita (CONSULTA requiere doctor; PRUEBA no).
 * - CA2: Las citas realizadas se marcan como REALIZADA y nunca se borran.
 * - CA3: En la reprogramación solo se modifican día y hora.
 * - CA4: Solo usuarios con rol ADMINISTRATIVO pueden invocar estas operaciones.
 */
public interface IGestionCitasAdminService {

    /**
     * Programa una nueva cita en el sistema validando permisos, tipo y ausencia de solapamientos.
     * @param idUsuarioAdmin Identificador del usuario que solicita la operación.
     * @param datos Datos de la cita a crear.
     * @return Resultado de la cita creada con estado inicial PROGRAMADA.
     */
    ResultadoCita programarCita(String idUsuarioAdmin, DatosCrearCita datos);

    /**
     * Reprograma una cita existente modificando exclusivamente su fecha y hora.
     * @param idUsuarioAdmin Identificador del usuario que solicita la operación.
     * @param idCita Identificador de la cita a reprogramar.
     * @param nuevaFechaHora Nueva fecha y hora asignada.
     * @return Resultado de la cita actualizada con estado REPROGRAMADA.
     */
    ResultadoCita reprogramarCita(String idUsuarioAdmin, String idCita, LocalDateTime nuevaFechaHora);

    /**
     * Marca una cita como realizada cuando tiene lugar.
     * @param idUsuarioAdmin Identificador del usuario administrativo.
     * @param idCita Identificador de la cita.
     * @return Resultado de la cita con estado REALIZADA.
     */
    ResultadoCita marcarCitaRealizada(String idUsuarioAdmin, String idCita);

    /**
     * Cancela una cita programada.
     * @param idUsuarioAdmin Identificador del usuario administrativo.
     * @param idCita Identificador de la cita a cancelar.
     * @return Resultado de la cita con estado CANCELADA.
     */
    ResultadoCita cancelarCita(String idUsuarioAdmin, String idCita);

    /**
     * Consulta los detalles de una cita por su identificador.
     * @param idUsuarioAdmin Identificador del usuario administrativo.
     * @param idCita Identificador de la cita.
     * @return Resultado con los datos de la cita.
     */
    ResultadoCita consultarCita(String idUsuarioAdmin, String idCita);

    /**
     * Obtiene todo el historial de citas de un paciente (incluyendo realizadas para historial clínico, D-12).
     * @param idUsuarioAdmin Identificador del usuario administrativo.
     * @param idPaciente Identificador del paciente.
     * @return Lista de resultados con las citas del paciente.
     */
    List<ResultadoCita> consultarHistorialPaciente(String idUsuarioAdmin, String idPaciente);
}

package es.uclm.esi.iso2.servidor.administracion.agendas;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato de servicio del servidor para el CU27 - Gestión de agenda diaria de los médicos.
 * <p>
 * Permite al personal administrativo consultar, registrar y modificar eventos en la agenda
 * diaria de los facultativos, detectando y alertando ante solapamientos de horario (D-24).
 */
public interface IGestionAgendaDiariaService {

    /**
     * Consulta los eventos programados para un doctor en una fecha concreta.
     *
     * @param idAdministrativo identificador del usuario administrativo que realiza la consulta
     * @param idDoctor identificador del médico
     * @param fecha fecha a consultar
     * @return lista de eventos ordenados por hora de inicio
     * @throws SecurityException si el usuario no tiene rol de administrativo
     * @throws IllegalArgumentException si falta algún dato obligatorio
     */
    List<ResultadoEventoAgenda> consultarAgendaDiaria(String idAdministrativo, String idDoctor, LocalDate fecha);

    /**
     * Registra un nuevo evento en la agenda diaria del doctor.
     *
     * @param idAdministrativo identificador del usuario administrativo
     * @param datos datos del evento a crear
     * @return resultado del evento creado
     * @throws SecurityException si el usuario no tiene rol de administrativo
     * @throws IllegalArgumentException si faltan datos obligatorios o las horas son incoherentes
     * @throws IllegalStateException si el evento solapa con otro evento existente del doctor en la misma fecha
     */
    ResultadoEventoAgenda crearEvento(String idAdministrativo, DatosCrearEvento datos);

    /**
     * Modifica un evento existente en la agenda diaria.
     *
     * @param idAdministrativo identificador del usuario administrativo
     * @param datos nuevos datos del evento
     * @return resultado del evento actualizado
     * @throws SecurityException si el usuario no tiene rol de administrativo
     * @throws IllegalArgumentException si el evento no existe, faltan datos o las horas son incoherentes
     * @throws IllegalStateException si el evento modificado solapa con otro evento del doctor en la misma fecha
     */
    ResultadoEventoAgenda modificarEvento(String idAdministrativo, DatosModificarEvento datos);

    /**
     * Consulta el detalle de un evento específico por su id.
     *
     * @param idAdministrativo identificador del usuario administrativo
     * @param idEvento identificador del evento
     * @return resultado del evento
     * @throws SecurityException si el usuario no tiene rol de administrativo
     * @throws IllegalArgumentException si el evento no existe o el id es inválido
     */
    ResultadoEventoAgenda consultarEvento(String idAdministrativo, String idEvento);
}

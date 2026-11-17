package es.uclm.esi.iso2.servidor.medico.agendas;

import java.time.LocalTime;

/**
 * Datos que envía el cliente para bloquear o desbloquear un hueco de una agenda (CU16).
 *
 * @param idAgenda    agenda a la que pertenece el hueco
 * @param inicioHueco hora de inicio del hueco
 * @param motivo      motivo del bloqueo; obligatorio al bloquear y se ignora al desbloquear
 */
public record DatosHueco(String idAgenda, LocalTime inicioHueco, String motivo) {
}

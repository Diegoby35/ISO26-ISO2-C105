package es.uclm.esi.iso2.servidor.administrador.auditoria;

import java.time.LocalDate;

/**
 * Filtros de la consulta de auditoría del administrador (CU35).
 *
 * @param idPaciente paciente (o historia clínica, que hoy se identifica igual, D-20) cuyos accesos se revisan
 * @param desde      primer día incluido; null para no limitar
 * @param hasta      último día incluido; null para no limitar
 */
public record DatosConsultaAuditoria(String idPaciente, LocalDate desde, LocalDate hasta) {
}

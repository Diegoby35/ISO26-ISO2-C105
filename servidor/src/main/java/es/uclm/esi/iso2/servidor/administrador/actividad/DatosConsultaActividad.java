package es.uclm.esi.iso2.servidor.administrador.actividad;

import java.time.LocalDate;

import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;

/**
 * Filtros de la consulta de la auditoría del sistema (CU34). Todos son opcionales: sin filtros se ven
 * todos los eventos.
 *
 * @param idUsuario usuario que provocó el evento; null o vacío para no filtrar
 * @param desde     primer día incluido; null para no limitar
 * @param hasta     último día incluido; null para no limitar
 * @param tipo      tipo de evento; null para todos
 */
public record DatosConsultaActividad(String idUsuario, LocalDate desde, LocalDate hasta, TipoEventoSistema tipo) {
}

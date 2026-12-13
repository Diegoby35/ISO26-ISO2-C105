package es.uclm.esi.iso2.servidor.administrador.reportes;

import java.time.LocalDate;

import es.uclm.esi.iso2.servidor.Rol;

/**
 * Filtros de un reporte de uso (CU38).
 *
 * @param desde       primer día del periodo (obligatorio, incluido)
 * @param hasta       último día del periodo (obligatorio, incluido; como muy tarde, ayer)
 * @param tipoUsuario tipo de usuario del que se quiere el reporte, o {@code null} para todos
 */
public record DatosReporteUso(LocalDate desde, LocalDate hasta, Rol tipoUsuario) {
}

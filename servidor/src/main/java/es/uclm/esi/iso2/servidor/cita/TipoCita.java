package es.uclm.esi.iso2.servidor.cita;

/**
 * Tipos de cita contemplados en el sistema de radiodiagnóstico y gestión asistencial.
 * - CONSULTA: Cita con médico especialista (requiere doctor asignado).
 * - PRUEBA_DIAGNOSTICA: Cita para prueba radiológica (requiere sala/equipo, no requiere doctor directo).
 */
public enum TipoCita {
    CONSULTA,
    PRUEBA_DIAGNOSTICA
}

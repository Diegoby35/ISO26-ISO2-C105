package es.uclm.esi.iso2.servidor.administracion.huecos;

import java.time.LocalDateTime;

/**
 * Resultado de la asignación manual de una entrada de lista de espera a un hueco libre (CU30).
 */
public record ResultadoAsignacionHueco(
        String idCita,
        String idAgenda,
        String idSalaOEquipo,
        LocalDateTime fechaHora,
        String idEntrada,
        String idPaciente,
        String idSolicitud,
        String aviso) {
}

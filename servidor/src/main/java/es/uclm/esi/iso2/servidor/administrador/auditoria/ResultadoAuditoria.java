package es.uclm.esi.iso2.servidor.administrador.auditoria;

import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;

/**
 * Resultado de la consulta de auditoría: los accesos a los datos clínicos de un paciente, del más reciente
 * al más antiguo. La lista no se puede modificar.
 *
 * @param idPaciente paciente consultado
 * @param desde      primer día del filtro, o null
 * @param hasta      último día del filtro, o null
 * @param accesos    trazas encontradas
 */
public record ResultadoAuditoria(String idPaciente, LocalDate desde, LocalDate hasta, List<AccesoClinico> accesos) {

    public ResultadoAuditoria {
        accesos = List.copyOf(accesos);
    }

    /** Número de accesos denegados, para destacarlos en la pantalla. */
    public long accesosDenegados() {
        return accesos.stream().filter(AccesoClinico::denegado).count();
    }
}

package es.uclm.esi.iso2.servidor.administracion.seguimiento;

import java.util.List;
import java.util.Objects;

/** Necesidades de cita de seguimiento pendientes de asignación (CU13). */
public record ResultadoNecesidadesCita(List<ResultadoNecesidadCita> necesidades) {

    public ResultadoNecesidadesCita {
        Objects.requireNonNull(necesidades, "La lista de necesidades es obligatoria");
        necesidades = List.copyOf(necesidades);
    }
}

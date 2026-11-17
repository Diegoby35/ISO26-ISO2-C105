package es.uclm.esi.iso2.servidor.medico.agendas;

import java.time.LocalTime;

import es.uclm.esi.iso2.servidor.agenda.EstadoHueco;

/**
 * Hueco de una agenda tal y como se envía al cliente.
 *
 * @param inicio        hora de inicio del hueco
 * @param fin           hora de fin del hueco
 * @param estado        libre, bloqueado u ocupado por una cita
 * @param motivoBloqueo motivo si está bloqueado; vacío en otro caso
 */
public record HuecoAgenda(LocalTime inicio, LocalTime fin, EstadoHueco estado, String motivoBloqueo) {

    public HuecoAgenda {
        motivoBloqueo = motivoBloqueo == null ? "" : motivoBloqueo;
    }
}

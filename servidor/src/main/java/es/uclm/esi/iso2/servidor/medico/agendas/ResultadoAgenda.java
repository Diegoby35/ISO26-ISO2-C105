package es.uclm.esi.iso2.servidor.medico.agendas;

import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.servidor.agenda.EstadoHueco;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Resultado del CU16 que se envía al cliente: datos de la jornada de la agenda y estado de cada hueco.
 * No incluye datos de pacientes: para gestionar la disponibilidad basta con saber que un hueco está
 * ocupado, no por quién (D-05).
 *
 * @param idAgenda            identificador de la agenda
 * @param idSalaOEquipo       sala o equipo en el que se realizan las pruebas
 * @param modalidad           modalidad de imagen de la sala o equipo
 * @param idMedicoResponsable médico responsable de la agenda
 * @param fecha               jornada
 * @param huecos              huecos de la jornada, en orden
 * @param gestionable         si el médico que consulta puede bloquear o desbloquear huecos
 */
public record ResultadoAgenda(
        String idAgenda,
        String idSalaOEquipo,
        Modalidad modalidad,
        String idMedicoResponsable,
        LocalDate fecha,
        List<HuecoAgenda> huecos,
        boolean gestionable) {

    public ResultadoAgenda {
        huecos = List.copyOf(huecos);
    }

    /** Número de huecos en los que todavía se puede citar. */
    public long huecosLibres() {
        return huecos.stream().filter(h -> h.estado() == EstadoHueco.LIBRE).count();
    }
}

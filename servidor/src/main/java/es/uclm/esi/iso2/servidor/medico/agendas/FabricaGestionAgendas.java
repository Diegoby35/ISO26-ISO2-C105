package es.uclm.esi.iso2.servidor.medico.agendas;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;

/**
 * Monta el servicio del CU16 con las implementaciones en memoria y datos de ejemplo ficticios (D-08).
 * Es el punto de entrada que usan los clientes mientras la comunicación sea simulada (D-13).
 */
public final class FabricaGestionAgendas {

    public static final String MEDICO_EJEMPLO = "MED-1";
    public static final String OTRO_MEDICO_EJEMPLO = "MED-2";

    private FabricaGestionAgendas() {
    }

    public static IGestionAgendasService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new AgendaRepositoryEnMemoria(), new CitaRepositoryEnMemoria(),
                Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe los repositorios y el reloj, para compartir agendas y citas con otros casos
     * de uso (por ejemplo, el CU25) y para poder probarla con una fecha fija.
     */
    public static IGestionAgendasService crearConDatosDeEjemplo(IAgendaRepository agendas, ICitaRepository citas,
                                                                Clock reloj) {
        LocalDate manana = LocalDate.now(reloj).plusDays(1);
        LocalDate pasado = manana.plusDays(1);
        agendas.guardar(new AgendaRealizacion("AG-RX-1", "SALA-RX-1", Modalidad.RADIOGRAFIA, MEDICO_EJEMPLO,
                manana, LocalTime.of(9, 0), LocalTime.of(11, 0), 15));
        agendas.guardar(new AgendaRealizacion("AG-TAC-1", "TAC-1", Modalidad.TAC, MEDICO_EJEMPLO,
                pasado, LocalTime.of(9, 0), LocalTime.of(12, 0), 30));
        agendas.guardar(new AgendaRealizacion("AG-RM-1", "RM-1", Modalidad.RESONANCIA, OTRO_MEDICO_EJEMPLO,
                manana, LocalTime.of(16, 0), LocalTime.of(19, 0), 45));
        // Una cita ya programada en la sala de radiografía, para ver un hueco ocupado
        citas.guardar(new Cita("CITA-EJ-1", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                manana.atTime(9, 30)));
        return new GestionAgendasServiceImpl(
                new ControlAccesoMedicoEnMemoria(Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)),
                agendas, citas, reloj);
    }
}

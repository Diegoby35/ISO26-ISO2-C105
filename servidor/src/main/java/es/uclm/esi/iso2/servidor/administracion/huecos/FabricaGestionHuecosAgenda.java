package es.uclm.esi.iso2.servidor.administracion.huecos;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.listaespera.FabricaGestionListaEspera;
import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Fábrica para ensamblar {@link IGestionHuecosAgendaService} con datos de ejemplo (CU30).
 */
public final class FabricaGestionHuecosAgenda {

    public static final String ADMINISTRATIVO_EJEMPLO = FabricaGestionListaEspera.ADMINISTRATIVO_EJEMPLO;
    public static final String AGENDA_EJEMPLO_RX = "AG-HUECOS-RX";
    public static final String AGENDA_EJEMPLO_RM = "AG-HUECOS-RM";
    public static final String SALA_EJEMPLO_RX = "SALA-RX-1";
    public static final String SALA_EJEMPLO_RM = "SALA-RM-1";

    private FabricaGestionHuecosAgenda() {
    }

    public static IGestionHuecosAgendaService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(
                new AgendaRepositoryEnMemoria(),
                new CitaRepositoryEnMemoria(),
                new ListaEsperaRepositoryEnMemoria(),
                new SolicitudRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                Clock.systemDefaultZone());
    }

    public static IGestionHuecosAgendaService crearConDatosDeEjemplo(
            IAgendaRepository agendas,
            ICitaRepository citas,
            IListaEsperaRepository listaEspera,
            ISolicitudRepository solicitudes,
            ICatalogoPruebas catalogo,
            Clock reloj) {
        FabricaGestionListaEspera.poblarDatosDeEjemplo(listaEspera, solicitudes, reloj);
        poblarDatosDeEjemplo(agendas, citas, reloj);
        return new GestionHuecosAgendaServiceImpl(
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMINISTRATIVO_EJEMPLO)),
                agendas, citas, listaEspera, solicitudes, catalogo, reloj);
    }

    public static void poblarDatosDeEjemplo(IAgendaRepository agendas, ICitaRepository citas, Clock reloj) {
        LocalDate manana = LocalDate.now(reloj).plusDays(1);
        if (agendas.buscarPorId(AGENDA_EJEMPLO_RX).isEmpty()) {
            AgendaRealizacion rx = new AgendaRealizacion(
                    AGENDA_EJEMPLO_RX, SALA_EJEMPLO_RX, Modalidad.RADIOGRAFIA, "MED-1",
                    manana, LocalTime.of(9, 0), LocalTime.of(10, 0), 30);
            agendas.guardar(rx);
            if (citas.buscarPorId("CITA-HUECO-CANC-RX").isEmpty()) {
                citas.guardar(new Cita("CITA-HUECO-CANC-RX", "PAC-3", TipoCita.PRUEBA_DIAGNOSTICA,
                        null, SALA_EJEMPLO_RX, LocalDateTime.of(manana, LocalTime.of(9, 0)),
                        EstadoCita.CANCELADA));
            }
        }
        if (agendas.buscarPorId(AGENDA_EJEMPLO_RM).isEmpty()) {
            AgendaRealizacion rm = new AgendaRealizacion(
                    AGENDA_EJEMPLO_RM, SALA_EJEMPLO_RM, Modalidad.RESONANCIA, "MED-2",
                    manana, LocalTime.of(11, 0), LocalTime.of(12, 0), 30);
            agendas.guardar(rm);
        }
    }
}

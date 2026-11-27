package es.uclm.esi.iso2.servidor.medico.agendas;

import java.time.Clock;
import java.util.Set;

import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;

/**
 * Monta el servicio del CU17 con las implementaciones en memoria y los mismos datos de ejemplo que el
 * CU16, para que el cliente web vea las mismas agendas en la consulta y en su detalle (D-18).
 * Es el punto de entrada que usan los clientes mientras la comunicación sea simulada (D-13).
 */
public final class FabricaConsultaAgendas {

    private FabricaConsultaAgendas() {
    }

    public static IConsultaAgendasService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new AgendaRepositoryEnMemoria(), new CitaRepositoryEnMemoria(),
                Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe los repositorios y el reloj, para compartir agendas y citas con el CU16 y
     * para poder probarla con una fecha fija. Los datos de ejemplo los carga la fábrica del CU16.
     */
    public static IConsultaAgendasService crearConDatosDeEjemplo(IAgendaRepository agendas, ICitaRepository citas,
                                                                 Clock reloj) {
        return crearConDatosDeEjemplo(agendas, citas, reloj, CatalogoPruebasEnMemoria.conDatosDeEjemplo());
    }

    /** Variante que además recibe el catálogo que configura el administrador (CU32, D-25). */
    public static IConsultaAgendasService crearConDatosDeEjemplo(IAgendaRepository agendas, ICitaRepository citas,
                                                                 Clock reloj, ICatalogoPruebas catalogo) {
        IGestionAgendasService gestion = FabricaGestionAgendas.crearConDatosDeEjemplo(agendas, citas, reloj);
        return new ConsultaAgendasServiceImpl(
                new ControlAccesoMedicoEnMemoria(
                        Set.of(FabricaGestionAgendas.MEDICO_EJEMPLO, FabricaGestionAgendas.OTRO_MEDICO_EJEMPLO)),
                agendas,
                catalogo,
                gestion,
                reloj);
    }
}

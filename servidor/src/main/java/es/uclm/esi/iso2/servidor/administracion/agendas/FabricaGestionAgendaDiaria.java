package es.uclm.esi.iso2.servidor.administracion.agendas;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.agenda.medico.EventoAgendaMedico;
import es.uclm.esi.iso2.servidor.agenda.medico.EventoAgendaMedicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.medico.IEventoAgendaMedicoRepository;
import es.uclm.esi.iso2.servidor.agenda.medico.TipoEvento;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.IParametrosCitacion;

/**
 * Fábrica para instanciar el servicio del CU27 con implementaciones en memoria y datos de prueba.
 */
public final class FabricaGestionAgendaDiaria {

    public static final String ADMINISTRATIVO_EJEMPLO = "ADMIN-CU27";
    public static final String MEDICO_EJEMPLO = "MED-CU27-1";
    public static final String OTRO_MEDICO_EJEMPLO = "MED-CU27-2";

    public static final String EVENTO_EJEMPLO_ID = "EV-EJ-1";

    private FabricaGestionAgendaDiaria() {
    }

    public static IGestionAgendaDiariaService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new EventoAgendaMedicoRepositoryEnMemoria(), Clock.systemDefaultZone());
    }

    public static IGestionAgendaDiariaService crearConDatosDeEjemplo(IEventoAgendaMedicoRepository repositorio, Clock reloj) {
        return crearConDatosDeEjemplo(repositorio, reloj, new CitaRepositoryEnMemoria(), HorarioCitacion::sinRestricciones);
    }

    /**
     * Variante completa que recibe también el repositorio de citas y los parámetros de citación
     * compartidos, para impedir registrar eventos incompatibles cuando el médico ya tiene pacientes citados.
     */
    public static IGestionAgendaDiariaService crearConDatosDeEjemplo(IEventoAgendaMedicoRepository repositorio,
                                                                      Clock reloj,
                                                                      ICitaRepository repositorioCitas,
                                                                      IParametrosCitacion parametrosCitacion) {
        IControlAccesoAdministrativo acceso = new ControlAccesoAdministrativoEnMemoria(
                Set.of(ADMINISTRATIVO_EJEMPLO, "ADMVO-1", "ADMIN-1"));
        poblarDatosDeEjemplo(repositorio, reloj);
        return new GestionAgendaDiariaServiceImpl(acceso, repositorio, reloj, repositorioCitas, parametrosCitacion);
    }

    public static void poblarDatosDeEjemplo(IEventoAgendaMedicoRepository repositorio, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);

        // Evento 1: Consulta matutina
        repositorio.guardar(new EventoAgendaMedico(
                EVENTO_EJEMPLO_ID,
                MEDICO_EJEMPLO,
                hoy,
                LocalTime.of(9, 0),
                LocalTime.of(11, 0),
                TipoEvento.CONSULTA,
                "Consultas externas de radiología"
        ));

        // Evento 2: Reunión de servicio
        repositorio.guardar(new EventoAgendaMedico(
                "EV-EJ-2",
                MEDICO_EJEMPLO,
                hoy,
                LocalTime.of(12, 0),
                LocalTime.of(13, 30),
                TipoEvento.REUNION,
                "Comité clínico de tumores"
        ));

        // Evento 3: Guardia de tarde para otro médico
        repositorio.guardar(new EventoAgendaMedico(
                "EV-EJ-3",
                OTRO_MEDICO_EJEMPLO,
                hoy,
                LocalTime.of(15, 0),
                LocalTime.of(22, 0),
                TipoEvento.GUARDIA,
                "Guardia de urgencias radiológicas"
        ));
    }
}
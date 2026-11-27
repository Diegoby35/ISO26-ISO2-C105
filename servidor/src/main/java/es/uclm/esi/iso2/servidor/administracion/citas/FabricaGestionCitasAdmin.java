package es.uclm.esi.iso2.servidor.administracion.citas;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;

import es.uclm.esi.iso2.servidor.agenda.medico.EventoAgendaMedicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.medico.IEventoAgendaMedicoRepository;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.IParametrosCitacion;

/**
 * Monta el servicio del CU25 con las implementaciones en memoria y datos de ejemplo ficticios (D-08).
 * Es el punto de entrada que usan los clientes mientras la comunicación sea simulada (D-13).
 */
public final class FabricaGestionCitasAdmin {

    public static final String ADMINISTRATIVO_EJEMPLO = "ADMVO-1";

    private FabricaGestionCitasAdmin() {
    }

    public static IGestionCitasAdminService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe el repositorio de citas y el reloj, para compartir las citas con otros casos de
     * uso (el CU16 marca como ocupados los huecos con cita) y para probarla con una fecha fija.
     */
    public static IGestionCitasAdminService crearConDatosDeEjemplo(ICitaRepository citas, Clock reloj) {
        return crearConDatosDeEjemplo(citas, reloj, HorarioCitacion::sinRestricciones);
    }

    /**
     * Variante que además recibe los parámetros de citación que configura el administrador (CU32, D-25),
     * para que un cambio de horario se aplique al momento a las citas que se programen o reprogramen.
     */
    public static IGestionCitasAdminService crearConDatosDeEjemplo(ICitaRepository citas, Clock reloj,
                                                                   IParametrosCitacion parametrosCitacion) {
        return crearConDatosDeEjemplo(citas, reloj, parametrosCitacion, new EventoAgendaMedicoRepositoryEnMemoria());
    }

    /**
     * Variante completa que recibe también el repositorio de eventos de la agenda diaria del médico
     * (CU27, D-24), para impedir citar a un doctor en franjas donde tenga eventos incompatibles.
     */
    public static IGestionCitasAdminService crearConDatosDeEjemplo(ICitaRepository citas, Clock reloj,
                                                                   IParametrosCitacion parametrosCitacion,
                                                                   IEventoAgendaMedicoRepository eventos) {
        LocalDate hoy = LocalDate.now(reloj);
        // Una consulta futura y una prueba ya realizada (historial, D-12) del paciente PAC-1
        citas.guardar(new Cita("CITA-EJ-2", "PAC-1", TipoCita.CONSULTA, "MED-1", null,
                hoy.plusDays(2).atTime(12, 0)));
        citas.guardar(new Cita("CITA-EJ-3", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                hoy.minusDays(7).atTime(10, 0), EstadoCita.REALIZADA));
        return new GestionCitasAdminServiceImpl(citas,
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMINISTRATIVO_EJEMPLO)), reloj,
                parametrosCitacion, eventos);
    }
}
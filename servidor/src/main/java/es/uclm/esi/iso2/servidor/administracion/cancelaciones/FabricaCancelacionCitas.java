package es.uclm.esi.iso2.servidor.administracion.cancelaciones;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cancelacion.ICancelacionRepository;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Monta el servicio del CU26 con datos de ejemplo. Usa el mismo administrativo que el CU25
 * ({@link FabricaGestionCitasAdmin#ADMINISTRATIVO_EJEMPLO}) y añade al repositorio compartido de citas tres
 * citas del paciente {@link #PACIENTE_EJEMPLO}: dos futuras que se pueden cancelar y una realizada que no.
 */
public final class FabricaCancelacionCitas {

    public static final String ADMINISTRATIVO_EJEMPLO = FabricaGestionCitasAdmin.ADMINISTRATIVO_EJEMPLO;
    public static final String PACIENTE_EJEMPLO = "PAC-2";
    public static final String CITA_CONSULTA = "CITA-CU26-1";
    public static final String CITA_PRUEBA = "CITA-CU26-2";
    public static final String CITA_REALIZADA = "CITA-CU26-3";

    private FabricaCancelacionCitas() {
    }

    public static ICancelacionCitasService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new CancelacionRepositoryEnMemoria(),
                Clock.systemDefaultZone());
    }

    public static ICancelacionCitasService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                  ICancelacionRepository cancelaciones, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        citas.guardar(new Cita(CITA_CONSULTA, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-2", null,
                hoy.plusDays(3).atTime(9, 30)));
        citas.guardar(new Cita(CITA_PRUEBA, PACIENTE_EJEMPLO, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                hoy.plusDays(5).atTime(11, 0)));
        citas.guardar(new Cita(CITA_REALIZADA, PACIENTE_EJEMPLO, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                hoy.minusDays(10).atTime(10, 0), EstadoCita.REALIZADA));
        return new CancelacionCitasServiceImpl(citas, cancelaciones,
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMINISTRATIVO_EJEMPLO)), reloj);
    }
}

package es.uclm.esi.iso2.servidor.paciente.cancelaciones;

import java.time.Clock;
import java.time.LocalDate;

import es.uclm.esi.iso2.servidor.cancelacion.CancelacionCita;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cancelacion.ICancelacionRepository;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/**
 * Monta el servicio del CU04 con datos de ejemplo ficticios (D-08). Es el punto de entrada de los clientes
 * mientras la comunicación sea simulada (D-13).
 *
 * <p>El paciente de ejemplo es {@link #PACIENTE_EJEMPLO} (PAC-3, el mismo que en el CU07) y tiene:</p>
 * <ul>
 *   <li>una consulta y una prueba programadas que puede cancelar;</li>
 *   <li>una consulta de ayer, que ya no se puede cancelar y no sale entre las pendientes;</li>
 *   <li>una cita que canceló el administrativo (CU26), que sale entre las canceladas sin su motivo interno.</li>
 * </ul>
 * <p>Además, PAC-1 tiene una cita programada, para probar que un paciente no cancela las citas de otro.</p>
 */
public final class FabricaCancelacionCitasPaciente {

    public static final String PACIENTE_EJEMPLO = FabricaHistorialPruebas.PACIENTE_EJEMPLO;
    public static final String OTRO_PACIENTE_EJEMPLO = FabricaHistorialPruebas.OTRO_PACIENTE_EJEMPLO;
    /** Consulta programada dentro de cuatro días. */
    public static final String CITA_CONSULTA = "CITA-CU04-1";
    /** Prueba programada dentro de seis días. */
    public static final String CITA_PRUEBA = "CITA-CU04-2";
    /** Consulta de ayer, todavía programada pero ya pasada. */
    public static final String CITA_PASADA = "CITA-CU04-3";
    /** Cita cancelada por el administrativo hace dos días. */
    public static final String CITA_CANCELADA_POR_ADMINISTRATIVO = "CITA-CU04-4";
    /** Cita programada de {@link #OTRO_PACIENTE_EJEMPLO}. */
    public static final String CITA_DE_OTRO_PACIENTE = "CITA-CU04-5";

    private FabricaCancelacionCitasPaciente() {
    }

    public static ICancelacionCitasPacienteService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new CancelacionRepositoryEnMemoria(),
                FabricaHistorialPruebas.registroPacientesDeEjemplo(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe las citas y las cancelaciones compartidas con el CU26 (así el administrativo ve las
     * cancelaciones del paciente y al revés), el registro de pacientes del CU23 y el reloj.
     */
    public static ICancelacionCitasPacienteService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                          ICancelacionRepository cancelaciones,
                                                                          IRegistroPacientes pacientes,
                                                                          Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        citas.guardar(new Cita(CITA_CONSULTA, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1", null,
                hoy.plusDays(4).atTime(12, 0)));
        citas.guardar(new Cita(CITA_PRUEBA, PACIENTE_EJEMPLO, TipoCita.PRUEBA_DIAGNOSTICA, null, "TAC-1",
                hoy.plusDays(6).atTime(8, 30)));
        citas.guardar(new Cita(CITA_PASADA, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1", null,
                hoy.minusDays(1).atTime(12, 0)));
        Cita cancelada = new Cita(CITA_CANCELADA_POR_ADMINISTRATIVO, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1",
                null, hoy.plusDays(2).atTime(13, 0), EstadoCita.CANCELADA);
        citas.guardar(cancelada);
        cancelaciones.anadir(new CancelacionCita("CAN-CU04-1", CITA_CANCELADA_POR_ADMINISTRATIVO, PACIENTE_EJEMPLO,
                cancelada.getFechaHora(), hoy.minusDays(2).atTime(9, 0), "ADMVO-1", OrigenCancelacion.ADMINISTRATIVO,
                "Ausencia del médico (nota interna)"));
        citas.guardar(new Cita(CITA_DE_OTRO_PACIENTE, OTRO_PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1", null,
                hoy.plusDays(5).atTime(12, 30)));
        return new CancelacionCitasPacienteServiceImpl(new ControlAccesoPacienteRegistrado(pacientes), citas,
                cancelaciones, reloj);
    }
}

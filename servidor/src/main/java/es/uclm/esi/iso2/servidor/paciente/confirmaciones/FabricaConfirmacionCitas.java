package es.uclm.esi.iso2.servidor.paciente.confirmaciones;

import java.time.Clock;
import java.time.LocalDate;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/**
 * Monta el servicio del CU02 con datos de ejemplo ficticios (D-08). Es el punto de entrada de los clientes
 * mientras la comunicación sea simulada (D-13).
 *
 * <p>El paciente de ejemplo es {@link #PACIENTE_EJEMPLO} (PAC-3, el mismo que en el CU01, el CU04 y el CU07) y
 * tiene, a horas que no usan los datos de ejemplo de los demás casos de uso (para no ocupar sus huecos al
 * compartir las citas):</p>
 * <ul>
 *   <li>una consulta programada dentro de 9 días, por confirmar ({@link #CONSULTA_POR_CONFIRMAR});</li>
 *   <li>una ecografía reprogramada para dentro de 12 días, por confirmar ({@link #PRUEBA_POR_CONFIRMAR});</li>
 *   <li>una consulta dentro de 11 días que confirmó ayer ({@link #CONSULTA_CONFIRMADA}).</li>
 * </ul>
 * <p>Además, PAC-1 tiene una consulta por confirmar, para probar que un paciente no confirma las citas de otro.</p>
 */
public final class FabricaConfirmacionCitas {

    public static final String PACIENTE_EJEMPLO = FabricaHistorialPruebas.PACIENTE_EJEMPLO;
    public static final String OTRO_PACIENTE_EJEMPLO = FabricaHistorialPruebas.OTRO_PACIENTE_EJEMPLO;
    public static final String CONSULTA_POR_CONFIRMAR = "CITA-CU02-1";
    public static final String PRUEBA_POR_CONFIRMAR = "CITA-CU02-2";
    public static final String CONSULTA_CONFIRMADA = "CITA-CU02-3";
    public static final String CITA_DE_OTRO_PACIENTE = "CITA-CU02-4";

    private FabricaConfirmacionCitas() {
    }

    public static IConfirmacionCitasService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new ConfirmacionCitaRepositoryEnMemoria(),
                FabricaHistorialPruebas.registroPacientesDeEjemplo(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe las citas compartidas (así el paciente confirma también las que programa el CU25), el
     * registro de confirmaciones que comparte con el CU01, el registro de pacientes del CU23 y el reloj.
     */
    public static IConfirmacionCitasService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                   IConfirmacionCitaRepository confirmaciones,
                                                                   IRegistroPacientes pacientes, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        citas.guardar(new Cita(CONSULTA_POR_CONFIRMAR, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-2", null,
                hoy.plusDays(9).atTime(16, 45)));
        citas.guardar(new Cita(PRUEBA_POR_CONFIRMAR, PACIENTE_EJEMPLO, TipoCita.PRUEBA_DIAGNOSTICA, null,
                "SALA-ECO-1", hoy.plusDays(12).atTime(17, 45), EstadoCita.REPROGRAMADA));
        Cita confirmada = new Cita(CONSULTA_CONFIRMADA, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1", null,
                hoy.plusDays(11).atTime(16, 15));
        citas.guardar(confirmada);
        confirmaciones.guardar(new ConfirmacionCita(CONSULTA_CONFIRMADA, PACIENTE_EJEMPLO, confirmada.getFechaHora(),
                hoy.minusDays(1).atTime(18, 30)));
        citas.guardar(new Cita(CITA_DE_OTRO_PACIENTE, OTRO_PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1", null,
                hoy.plusDays(9).atTime(17, 15)));
        return new ConfirmacionCitasServiceImpl(new ControlAccesoPacienteRegistrado(pacientes), citas, confirmaciones,
                reloj);
    }
}

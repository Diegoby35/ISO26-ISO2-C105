package es.uclm.esi.iso2.servidor.paciente.citas;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ConfirmacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.IConfirmacionCitaRepository;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU01 con datos de ejemplo ficticios (D-08). Es el punto de entrada de los clientes
 * mientras la comunicación sea simulada (D-13).
 *
 * <p>El paciente de ejemplo es {@link #PACIENTE_EJEMPLO} (PAC-3, el mismo que en el CU07) y tiene, a horas que
 * no usan los datos de ejemplo de los demás casos de uso (para no ocupar sus huecos al compartir las citas):</p>
 * <ul>
 *   <li>una consulta programada dentro de 3 días ({@link #CONSULTA_PROXIMA});</li>
 *   <li>una ecografía reprogramada para dentro de 10 días ({@link #PRUEBA_REPROGRAMADA});</li>
 *   <li>una radiografía de tórax realizada hace 20 días ({@link #PRUEBA_REALIZADA});</li>
 *   <li>una consulta cancelada para dentro de 5 días ({@link #CONSULTA_CANCELADA});</li>
 *   <li>una prueba sin solicitud que era ayer y no se realizó ({@link #PRUEBA_NO_REALIZADA}).</li>
 * </ul>
 * <p>Además, PAC-1 tiene una consulta próxima, para probar que un paciente no ve las citas de otro.</p>
 */
public final class FabricaConsultaCitasPaciente {

    public static final String PACIENTE_EJEMPLO = "PAC-3";
    public static final String OTRO_PACIENTE_EJEMPLO = "PAC-1";
    public static final String CONSULTA_PROXIMA = "CITA-CU01-1";
    public static final String PRUEBA_REPROGRAMADA = "CITA-CU01-2";
    public static final String PRUEBA_REALIZADA = "CITA-CU01-3";
    public static final String CONSULTA_CANCELADA = "CITA-CU01-4";
    public static final String PRUEBA_NO_REALIZADA = "CITA-CU01-5";
    public static final String CITA_DE_OTRO_PACIENTE = "CITA-CU01-6";

    private FabricaConsultaCitasPaciente() {
    }

    public static IConsultaCitasPacienteService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                registroPacientesDeEjemplo(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe los repositorios compartidos, el registro de pacientes (CU23), el catálogo (CU32) y el
     * reloj, para que el paciente vea también las citas que programan, cancelan o realizan los demás casos de uso.
     */
    public static IConsultaCitasPacienteService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                       ISolicitudRepository solicitudes,
                                                                       IRegistroPacientes pacientes,
                                                                       ICatalogoPruebas catalogo, Clock reloj) {
        return crearConDatosDeEjemplo(citas, solicitudes, pacientes, catalogo,
                new ConfirmacionCitaRepositoryEnMemoria(), reloj);
    }

    /**
     * Variante que además recibe el registro de confirmaciones del CU02, para que el paciente vea aquí qué citas
     * tiene confirmadas (D-45).
     */
    public static IConsultaCitasPacienteService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                       ISolicitudRepository solicitudes,
                                                                       IRegistroPacientes pacientes,
                                                                       ICatalogoPruebas catalogo,
                                                                       IConfirmacionCitaRepository confirmaciones,
                                                                       Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        citas.guardar(new Cita(CONSULTA_PROXIMA, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1", null,
                hoy.plusDays(3).atTime(12, 15)));
        solicitudes.guardar(solicitud("SOL-CU01-1", "ECO-ABD", hoy.minusDays(15), EstadoSolicitud.CITADA));
        citas.guardar(new Cita(PRUEBA_REPROGRAMADA, PACIENTE_EJEMPLO, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO-1",
                hoy.plusDays(10).atTime(11, 15), EstadoCita.REPROGRAMADA, "SOL-CU01-1"));
        solicitudes.guardar(solicitud("SOL-CU01-2", "RX-TORAX", hoy.minusDays(30), EstadoSolicitud.REALIZADA));
        citas.guardar(new Cita(PRUEBA_REALIZADA, PACIENTE_EJEMPLO, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                hoy.minusDays(20).atTime(10, 0), EstadoCita.REALIZADA, "SOL-CU01-2"));
        citas.guardar(new Cita(CONSULTA_CANCELADA, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-2", null,
                hoy.plusDays(5).atTime(12, 0), EstadoCita.CANCELADA));
        citas.guardar(new Cita(PRUEBA_NO_REALIZADA, PACIENTE_EJEMPLO, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                hoy.minusDays(1).atTime(8, 0), EstadoCita.PROGRAMADA));
        citas.guardar(new Cita(CITA_DE_OTRO_PACIENTE, OTRO_PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1", null,
                hoy.plusDays(2).atTime(13, 0)));
        return new ConsultaCitasPacienteServiceImpl(new ControlAccesoPacienteRegistrado(pacientes), citas, solicitudes,
                catalogo, confirmaciones, reloj);
    }

    /** Los pacientes de ejemplo de los demás casos de uso (PAC-1 a PAC-3), cuando no se comparte el del CU23. */
    public static IRegistroPacientes registroPacientesDeEjemplo() {
        return new RegistroPacientesEnMemoria(Map.of(
                OTRO_PACIENTE_EJEMPLO, Set.of("MED-1"),
                "PAC-2", Set.of("MED-2"),
                PACIENTE_EJEMPLO, Set.of("MED-1", "MED-2")));
    }

    private static SolicitudPruebaDiagnostica solicitud(String id, String codigo, LocalDate dia, EstadoSolicitud estado) {
        return new SolicitudPruebaDiagnostica(id, PACIENTE_EJEMPLO, "MED-1", codigo, "Indicación de ejemplo",
                "Justificación de ejemplo", Prioridad.ORDINARIA, dia.atTime(9, 0), estado);
    }
}

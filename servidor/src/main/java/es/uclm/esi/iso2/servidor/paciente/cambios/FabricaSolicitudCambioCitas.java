package es.uclm.esi.iso2.servidor.paciente.cambios;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/**
 * Monta el servicio del CU03 con datos de ejemplo ficticios (D-08). Es el punto de entrada de los clientes
 * mientras la comunicación sea simulada (D-13).
 *
 * <p>El paciente de ejemplo es {@link #PACIENTE_EJEMPLO} (PAC-3, el mismo que en los demás casos de uso del
 * paciente) y tiene, a horas que no usan los datos de ejemplo de los demás casos de uso:</p>
 * <ul>
 *   <li>una consulta dentro de 8 días a la que puede pedir cambio ({@link #CONSULTA_CAMBIABLE});</li>
 *   <li>una prueba dentro de 13 días cuyo cambio pidió ayer y está pendiente ({@link #PRUEBA_CON_SOLICITUD}).</li>
 * </ul>
 * <p>Además, PAC-1 tiene una consulta, para probar que un paciente no pide cambios de las citas de otro.</p>
 */
public final class FabricaSolicitudCambioCitas {

    public static final String PACIENTE_EJEMPLO = FabricaHistorialPruebas.PACIENTE_EJEMPLO;
    public static final String OTRO_PACIENTE_EJEMPLO = FabricaHistorialPruebas.OTRO_PACIENTE_EJEMPLO;
    public static final String CONSULTA_CAMBIABLE = "CITA-CU03-1";
    public static final String PRUEBA_CON_SOLICITUD = "CITA-CU03-2";
    public static final String CITA_DE_OTRO_PACIENTE = "CITA-CU03-3";
    public static final String SOLICITUD_EJEMPLO = "CAMB-CU03-1";

    private FabricaSolicitudCambioCitas() {
    }

    public static ISolicitudCambioCitasService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudCambioRepositoryEnMemoria(),
                FabricaHistorialPruebas.registroPacientesDeEjemplo(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe las citas compartidas (así el paciente puede pedir el cambio también de las que programa
     * el CU25), el registro de solicitudes de cambio, el registro de pacientes del CU23 y el reloj.
     */
    public static ISolicitudCambioCitasService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                      ISolicitudCambioRepository solicitudes,
                                                                      IRegistroPacientes pacientes, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        citas.guardar(new Cita(CONSULTA_CAMBIABLE, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-2", null,
                hoy.plusDays(8).atTime(17, 30)));
        Cita prueba = new Cita(PRUEBA_CON_SOLICITUD, PACIENTE_EJEMPLO, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                hoy.plusDays(13).atTime(18, 15), EstadoCita.PROGRAMADA);
        citas.guardar(prueba);
        solicitudes.anadir(new SolicitudCambioCita(SOLICITUD_EJEMPLO, PRUEBA_CON_SOLICITUD, PACIENTE_EJEMPLO,
                prueba.getFechaHora(), "Coincide con un examen", List.of(
                        new PreferenciaCambio(hoy.plusDays(15), FranjaHoraria.MANANA),
                        new PreferenciaCambio(hoy.plusDays(16), FranjaHoraria.INDIFERENTE)),
                hoy.minusDays(1).atTime(19, 0), EstadoSolicitudCambio.PENDIENTE));
        citas.guardar(new Cita(CITA_DE_OTRO_PACIENTE, OTRO_PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1", null,
                hoy.plusDays(8).atTime(18, 45)));
        return new SolicitudCambioCitasServiceImpl(new ControlAccesoPacienteRegistrado(pacientes), citas, solicitudes,
                reloj);
    }
}

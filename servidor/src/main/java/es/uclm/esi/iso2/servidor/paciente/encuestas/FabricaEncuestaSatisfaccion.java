package es.uclm.esi.iso2.servidor.paciente.encuestas;

import java.time.Clock;
import java.time.LocalDate;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU09 con datos de ejemplo ficticios (D-08). Es el punto de entrada de los clientes
 * mientras la comunicación sea simulada (D-13).
 *
 * <p>El paciente de ejemplo es {@link #PACIENTE_EJEMPLO} (PAC-3, el mismo que en los demás casos de uso del
 * paciente) y tiene:</p>
 * <ul>
 *   <li>una mamografía realizada hace 3 días, sin valorar ({@link #PRUEBA_POR_VALORAR});</li>
 *   <li>una ecografía realizada hace 25 días que ya valoró ({@link #PRUEBA_VALORADA});</li>
 *   <li>una consulta realizada hace 2 días, que no tiene encuesta ({@link #CONSULTA_REALIZADA});</li>
 *   <li>una prueba programada dentro de 15 días, que todavía no se puede valorar ({@link #PRUEBA_PROGRAMADA}).</li>
 * </ul>
 * <p>Además, PAC-1 tiene una prueba realizada, para probar que un paciente no valora las pruebas de otro. Al
 * compartir las citas, el paciente ve también las pruebas realizadas de los demás casos de uso (CU07, CU20).</p>
 */
public final class FabricaEncuestaSatisfaccion {

    public static final String PACIENTE_EJEMPLO = FabricaHistorialPruebas.PACIENTE_EJEMPLO;
    public static final String OTRO_PACIENTE_EJEMPLO = FabricaHistorialPruebas.OTRO_PACIENTE_EJEMPLO;
    public static final String PRUEBA_POR_VALORAR = "CITA-CU09-1";
    public static final String PRUEBA_VALORADA = "CITA-CU09-2";
    public static final String CONSULTA_REALIZADA = "CITA-CU09-3";
    public static final String PRUEBA_PROGRAMADA = "CITA-CU09-4";
    public static final String PRUEBA_DE_OTRO_PACIENTE = "CITA-CU09-5";

    private FabricaEncuestaSatisfaccion() {
    }

    public static IEncuestaSatisfaccionService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                new RealizacionRepositoryEnMemoria(), new EncuestaRepositoryEnMemoria(),
                FabricaHistorialPruebas.registroPacientesDeEjemplo(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe las citas, solicitudes y realizaciones compartidas (así el paciente valora también las
     * pruebas que registra el CU20), el registro de encuestas, el de pacientes del CU23, el catálogo y el reloj.
     */
    public static IEncuestaSatisfaccionService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                      ISolicitudRepository solicitudes,
                                                                      IRealizacionRepository realizaciones,
                                                                      IEncuestaRepository encuestas,
                                                                      IRegistroPacientes pacientes,
                                                                      ICatalogoPruebas catalogo, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        pruebaRealizada(citas, solicitudes, realizaciones, PRUEBA_POR_VALORAR, "SOL-CU09-1", PACIENTE_EJEMPLO, "MAMO",
                hoy.minusDays(3));
        pruebaRealizada(citas, solicitudes, realizaciones, PRUEBA_VALORADA, "SOL-CU09-2", PACIENTE_EJEMPLO, "ECO-ABD",
                hoy.minusDays(25));
        encuestas.anadir(new EncuestaSatisfaccion(PRUEBA_VALORADA, PACIENTE_EJEMPLO, 4,
                "Me atendieron muy rápido, aunque la sala de espera estaba llena", hoy.minusDays(24).atTime(18, 0)));
        citas.guardar(new Cita(CONSULTA_REALIZADA, PACIENTE_EJEMPLO, TipoCita.CONSULTA, "MED-1", null,
                hoy.minusDays(2).atTime(13, 45), EstadoCita.REALIZADA));
        solicitudes.guardar(solicitud("SOL-CU09-3", PACIENTE_EJEMPLO, "RX-TORAX", hoy, EstadoSolicitud.CITADA));
        citas.guardar(new Cita(PRUEBA_PROGRAMADA, PACIENTE_EJEMPLO, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                hoy.plusDays(15).atTime(18, 30), EstadoCita.PROGRAMADA, "SOL-CU09-3"));
        pruebaRealizada(citas, solicitudes, realizaciones, PRUEBA_DE_OTRO_PACIENTE, "SOL-CU09-4", OTRO_PACIENTE_EJEMPLO,
                "TAC-ABD", hoy.minusDays(4));
        return new EncuestaSatisfaccionServiceImpl(new ControlAccesoPacienteRegistrado(pacientes), citas, solicitudes,
                catalogo, realizaciones, encuestas, reloj);
    }

    /** Solicitud, cita realizada y registro de realización de una prueba (D-20), como en el CU07. */
    private static void pruebaRealizada(ICitaRepository citas, ISolicitudRepository solicitudes,
                                        IRealizacionRepository realizaciones, String idCita, String idSolicitud,
                                        String idPaciente, String tipoPrueba, LocalDate dia) {
        solicitudes.guardar(solicitud(idSolicitud, idPaciente, tipoPrueba, dia, EstadoSolicitud.REALIZADA));
        citas.guardar(new Cita(idCita, idPaciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", dia.atTime(13, 15),
                EstadoCita.REALIZADA, idSolicitud));
        realizaciones.guardar(new RegistroRealizacion(idCita, idSolicitud, "MED-1", dia.atTime(13, 30),
                "Sin incidencias", true, true));
    }

    private static SolicitudPruebaDiagnostica solicitud(String id, String idPaciente, String tipoPrueba, LocalDate dia,
                                                        EstadoSolicitud estado) {
        return new SolicitudPruebaDiagnostica(id, idPaciente, "MED-1", tipoPrueba, "Indicación de ejemplo",
                "Justificación de ejemplo", Prioridad.ORDINARIA, dia.minusDays(10).atTime(9, 0), estado);
    }
}

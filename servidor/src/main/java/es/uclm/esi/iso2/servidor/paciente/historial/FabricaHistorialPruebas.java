package es.uclm.esi.iso2.servidor.paciente.historial;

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
import es.uclm.esi.iso2.servidor.informe.EstadoInforme;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU07 con datos de ejemplo ficticios (D-08). Es el punto de entrada de los clientes
 * mientras la comunicación sea simulada (D-13).
 *
 * <p>El paciente de ejemplo es {@link #PACIENTE_EJEMPLO} (PAC-3, que tiene ficha en el CU23) y tiene:</p>
 * <ul>
 *   <li>una radiografía de tórax informada y corregida después (se ve la versión 2, la vigente);</li>
 *   <li>una ecografía abdominal con el informe todavía en borrador (sale "pendiente de informe");</li>
 *   <li>un TAC abdominal realizado ayer, sin informe;</li>
 *   <li>una resonancia programada para dentro de una semana, que no sale en el historial.</li>
 * </ul>
 * <p>Además, PAC-1 tiene una mamografía realizada, para probar que un paciente no ve las pruebas de otro.</p>
 */
public final class FabricaHistorialPruebas {

    public static final String PACIENTE_EJEMPLO = "PAC-3";
    public static final String OTRO_PACIENTE_EJEMPLO = "PAC-1";
    /** Radiografía de tórax con el informe firmado y corregido (versión 2 vigente). */
    public static final String PRUEBA_INFORMADA = "CITA-CU07-1";
    /** Ecografía abdominal con el informe en borrador. */
    public static final String PRUEBA_INFORME_EN_BORRADOR = "CITA-CU07-2";
    /** TAC abdominal realizado ayer, todavía sin informe. */
    public static final String PRUEBA_SIN_INFORME = "CITA-CU07-3";
    /** Resonancia de rodilla programada, todavía no realizada. */
    public static final String PRUEBA_PROGRAMADA = "CITA-CU07-4";
    /** Mamografía realizada de {@link #OTRO_PACIENTE_EJEMPLO}. */
    public static final String PRUEBA_DE_OTRO_PACIENTE = "CITA-CU07-5";

    private FabricaHistorialPruebas() {
    }

    public static IHistorialPruebasService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                new RealizacionRepositoryEnMemoria(), new InformeRepositoryEnMemoria(),
                registroPacientesDeEjemplo(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe los repositorios compartidos, el registro de pacientes (CU23), el catálogo (CU32) y el
     * reloj, para que el paciente vea también las pruebas que registran el CU20 y informa el CU18.
     */
    public static IHistorialPruebasService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                  ISolicitudRepository solicitudes,
                                                                  IRealizacionRepository realizaciones,
                                                                  IInformeRepository informes,
                                                                  IRegistroPacientes pacientes,
                                                                  ICatalogoPruebas catalogo, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        prueba(citas, solicitudes, realizaciones, PRUEBA_INFORMADA, "SOL-CU07-1", PACIENTE_EJEMPLO, "RX-TORAX",
                hoy.minusDays(40), EstadoSolicitud.INFORMADA);
        informes.guardar(new Informe("INF-CU07-1", PRUEBA_INFORMADA, "SOL-CU07-1", PACIENTE_EJEMPLO, 1, null,
                EstadoInforme.FIRMADO, "Pulmones bien expandidos, sin condensaciones",
                "Radiografía de tórax sin hallazgos", "Sin recomendaciones", "MED-1",
                hoy.minusDays(39).atTime(10, 0), hoy.minusDays(39).atTime(10, 0)));
        informes.guardar(new Informe("INF-CU07-2", PRUEBA_INFORMADA, "SOL-CU07-1", PACIENTE_EJEMPLO, 2,
                "INF-CU07-1", EstadoInforme.FIRMADO,
                "Pulmones bien expandidos, sin condensaciones. Pequeño nódulo calcificado en el lóbulo superior derecho",
                "Granuloma calcificado, de aspecto benigno", "No precisa seguimiento", "MED-1",
                hoy.minusDays(35).atTime(12, 0), hoy.minusDays(35).atTime(12, 0)));

        prueba(citas, solicitudes, realizaciones, PRUEBA_INFORME_EN_BORRADOR, "SOL-CU07-2", PACIENTE_EJEMPLO,
                "ECO-ABD", hoy.minusDays(6), EstadoSolicitud.REALIZADA);
        informes.guardar(Informe.primerBorrador("INF-CU07-3", PRUEBA_INFORME_EN_BORRADOR, "SOL-CU07-2",
                PACIENTE_EJEMPLO, "Borrador: vesícula sin litiasis", null, null, "MED-2",
                hoy.minusDays(5).atTime(9, 0)));

        prueba(citas, solicitudes, realizaciones, PRUEBA_SIN_INFORME, "SOL-CU07-3", PACIENTE_EJEMPLO, "TAC-ABD",
                hoy.minusDays(1), EstadoSolicitud.REALIZADA);

        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-CU07-4", PACIENTE_EJEMPLO, "MED-1", "RM-RODILLA",
                "Dolor de rodilla tras caída", "Descartar rotura de menisco", Prioridad.ORDINARIA,
                hoy.minusDays(10).atTime(9, 0), EstadoSolicitud.CITADA));
        citas.guardar(new Cita(PRUEBA_PROGRAMADA, PACIENTE_EJEMPLO, TipoCita.PRUEBA_DIAGNOSTICA, null, "RM-1",
                hoy.plusDays(7).atTime(16, 0), EstadoCita.PROGRAMADA, "SOL-CU07-4"));

        prueba(citas, solicitudes, realizaciones, PRUEBA_DE_OTRO_PACIENTE, "SOL-CU07-5", OTRO_PACIENTE_EJEMPLO,
                "MAMO", hoy.minusDays(15), EstadoSolicitud.REALIZADA);

        return new HistorialPruebasServiceImpl(new ControlAccesoPacienteRegistrado(pacientes), citas, solicitudes,
                catalogo, realizaciones, informes);
    }

    /** Los pacientes de ejemplo de los demás casos de uso (PAC-1 a PAC-3), cuando no se comparte el del CU23. */
    public static IRegistroPacientes registroPacientesDeEjemplo() {
        return new RegistroPacientesEnMemoria(Map.of(
                OTRO_PACIENTE_EJEMPLO, Set.of("MED-1"),
                "PAC-2", Set.of("MED-2"),
                PACIENTE_EJEMPLO, Set.of("MED-1", "MED-2")));
    }

    /** Solicitud, cita realizada y registro de realización de una prueba (D-20). */
    private static void prueba(ICitaRepository citas, ISolicitudRepository solicitudes,
                               IRealizacionRepository realizaciones, String idCita, String idSolicitud,
                               String idPaciente, String tipoPrueba, LocalDate dia, EstadoSolicitud estado) {
        solicitudes.guardar(new SolicitudPruebaDiagnostica(idSolicitud, idPaciente, "MED-1", tipoPrueba,
                "Indicación de ejemplo", "Justificación de ejemplo", Prioridad.ORDINARIA,
                dia.minusDays(10).atTime(9, 0), estado));
        citas.guardar(new Cita(idCita, idPaciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                dia.atTime(10, 0), EstadoCita.REALIZADA, idSolicitud));
        realizaciones.guardar(new RegistroRealizacion(idCita, idSolicitud, "MED-1", dia.atTime(10, 20), null,
                false, false));
    }
}

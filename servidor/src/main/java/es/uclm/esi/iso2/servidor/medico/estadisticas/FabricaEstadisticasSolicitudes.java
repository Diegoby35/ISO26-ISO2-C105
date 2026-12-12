package es.uclm.esi.iso2.servidor.medico.estadisticas;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaSolicitudPruebas;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.IPrescripcionSeguimientoRepository;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU22 (D-51). Es el punto de entrada de los clientes mientras la comunicación sea
 * simulada (D-13).
 *
 * <p>Integrado con los demás casos de uso, el CU22 no crea datos: calcula sobre los repositorios compartidos
 * ({@link #crear}). Para usarlo solo, {@link #crearConDatosDeEjemplo()} crea solicitudes ficticias del médico de
 * ejemplo en todos los estados y prioridades, una de otro médico que no debe contar, y una prescripción de
 * seguimiento con una revisión cumplida.</p>
 */
public final class FabricaEstadisticasSolicitudes {

    public static final String MEDICO_EJEMPLO = FabricaSolicitudPruebas.MEDICO_EJEMPLO;
    public static final String OTRO_MEDICO_EJEMPLO = FabricaSolicitudPruebas.OTRO_MEDICO_EJEMPLO;

    private FabricaEstadisticasSolicitudes() {
    }

    /** Servicio sobre los repositorios compartidos de la aplicación, sin añadir datos. */
    public static IEstadisticasSolicitudesService crear(ISolicitudRepository solicitudes, ICitaRepository citas,
                                                        IRealizacionRepository realizaciones,
                                                        IPrescripcionSeguimientoRepository prescripciones,
                                                        ICatalogoPruebas catalogo, Clock reloj) {
        return new EstadisticasSolicitudesServiceImpl(
                new ControlAccesoMedicoEnMemoria(Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)), solicitudes, citas,
                realizaciones, prescripciones, catalogo, reloj);
    }

    public static IEstadisticasSolicitudesService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(Clock.systemDefaultZone());
    }

    /** Servicio solo, con sus propios datos de ejemplo alrededor de la fecha del reloj. */
    public static IEstadisticasSolicitudesService crearConDatosDeEjemplo(Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        SolicitudRepositoryEnMemoria solicitudes = new SolicitudRepositoryEnMemoria();
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        RealizacionRepositoryEnMemoria realizaciones = new RealizacionRepositoryEnMemoria();
        PrescripcionSeguimientoRepositoryEnMemoria prescripciones = new PrescripcionSeguimientoRepositoryEnMemoria();

        // Urgente realizada: pedida hace 20 días, citada y hecha hace 18
        solicitudes.guardar(solicitud("SOL-CU22-1", "PAC-2", MEDICO_EJEMPLO, "ECO-ABD", Prioridad.URGENTE,
                hoy.minusDays(20), EstadoSolicitud.REALIZADA));
        prueba(citas, realizaciones, "CITA-CU22-1", "PAC-2", "SOL-CU22-1", hoy.minusDays(18), EstadoCita.REALIZADA);
        // Preferente citada: pedida hace 15 días, cita dentro de 3
        solicitudes.guardar(solicitud("SOL-CU22-2", "PAC-3", MEDICO_EJEMPLO, "TAC-ABD", Prioridad.PREFERENTE,
                hoy.minusDays(15), EstadoSolicitud.CITADA));
        prueba(citas, realizaciones, "CITA-CU22-2", "PAC-3", "SOL-CU22-2", hoy.plusDays(3), EstadoCita.PROGRAMADA);
        // Ordinaria sin citar: pedida hace 10 días
        solicitudes.guardar(solicitud("SOL-CU22-3", "PAC-1", MEDICO_EJEMPLO, "RX-TORAX", Prioridad.ORDINARIA,
                hoy.minusDays(10), EstadoSolicitud.PENDIENTE));
        // Ordinaria informada: pedida hace 30 días y hecha hace 25 (cumple una revisión del seguimiento)
        solicitudes.guardar(solicitud("SOL-CU22-4", "PAC-1", MEDICO_EJEMPLO, "ECO-ABD", Prioridad.ORDINARIA,
                hoy.minusDays(30), EstadoSolicitud.INFORMADA));
        prueba(citas, realizaciones, "CITA-CU22-4", "PAC-1", "SOL-CU22-4", hoy.minusDays(25), EstadoCita.REALIZADA);
        // Ordinaria cancelada: pedida hace 8 días, su cita se canceló
        solicitudes.guardar(solicitud("SOL-CU22-5", "PAC-2", MEDICO_EJEMPLO, "TAC-ABD", Prioridad.ORDINARIA,
                hoy.minusDays(8), EstadoSolicitud.CANCELADA));
        prueba(citas, realizaciones, "CITA-CU22-5", "PAC-2", "SOL-CU22-5", hoy.plusDays(1), EstadoCita.CANCELADA);
        // De otro médico: no cuenta en las estadísticas del médico de ejemplo
        solicitudes.guardar(solicitud("SOL-CU22-6", "PAC-3", OTRO_MEDICO_EJEMPLO, "MAMO", Prioridad.URGENTE,
                hoy.minusDays(5), EstadoSolicitud.PENDIENTE));

        // Seguimiento mensual de 4 revisiones que empezó hace dos meses: vencen la de hace dos meses, la de hace
        // uno (cumplida por SOL-CU22-4) y la de hoy
        prescripciones.guardar(new PrescripcionSeguimiento("PSG-CU22-1", "PAC-1", MEDICO_EJEMPLO, "ECO-ABD",
                MotivoSeguimiento.CONTROL_NODULOS, "Control de ejemplo",
                new Periodicidad(1, UnidadPeriodicidad.MESES, 4), hoy.minusMonths(2),
                hoy.minusMonths(2).atTime(9, 0), EstadoPrescripcion.ACTIVA));

        return crear(solicitudes, citas, realizaciones, prescripciones, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                reloj);
    }

    private static SolicitudPruebaDiagnostica solicitud(String id, String paciente, String medico, String tipo,
                                                        Prioridad prioridad, LocalDate dia, EstadoSolicitud estado) {
        return new SolicitudPruebaDiagnostica(id, paciente, medico, tipo, "Indicación de ejemplo",
                "Justificación de ejemplo", prioridad, dia.atTime(9, 0), estado);
    }

    private static void prueba(CitaRepositoryEnMemoria citas, RealizacionRepositoryEnMemoria realizaciones,
                               String idCita, String paciente, String idSolicitud, LocalDate dia, EstadoCita estado) {
        citas.guardar(new Cita(idCita, paciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-CU22-1", dia.atTime(10, 0),
                estado, idSolicitud));
        if (estado == EstadoCita.REALIZADA) {
            realizaciones.guardar(new RegistroRealizacion(idCita, idSolicitud, MEDICO_EJEMPLO, dia.atTime(10, 15),
                    null, true, true));
        }
    }
}

package es.uclm.esi.iso2.servidor.medico.incidencias;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU21 con las implementaciones en memoria y datos de ejemplo ficticios (D-08, D-35): una
 * prueba de ayer que admite incidencias (con una ya registrada), una de mañana y otra cancelada, que no las
 * admiten. Es el punto de entrada de los clientes mientras la comunicación sea simulada (D-13).
 */
public final class FabricaRegistroIncidencias {

    public static final String MEDICO_EJEMPLO = "MED-1";
    public static final String OTRO_MEDICO_EJEMPLO = "MED-2";
    /** Ecografía abdominal de ayer, todavía programada (por ejemplo, el paciente no acudió): admite incidencias. */
    public static final String CITA_PASADA = "CITA-EJ-21A";
    /** Resonancia de rodilla de mañana: todavía no admite incidencias. */
    public static final String CITA_FUTURA = "CITA-EJ-21B";
    /** Radiografía de tórax cancelada: no admite incidencias. */
    public static final String CITA_CANCELADA = "CITA-EJ-21C";

    private FabricaRegistroIncidencias() {
    }

    public static IRegistroIncidenciasService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                new IncidenciaRepositoryEnMemoria(), Clock.systemDefaultZone(), CatalogoPruebasEnMemoria.conDatosDeEjemplo());
    }

    /**
     * Variante que recibe los repositorios, el reloj y el catálogo, para compartir las citas y las solicitudes
     * con el CU20 (y el catálogo con el CU32) y para probarla con una fecha fija.
     */
    public static IRegistroIncidenciasService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                     ISolicitudRepository solicitudes,
                                                                     IIncidenciaRepository incidencias,
                                                                     Clock reloj, ICatalogoPruebas catalogo) {
        Objects.requireNonNull(incidencias);
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate ayer = hoy.minusDays(1);
        LocalDate manana = hoy.plusDays(1);
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-21A", "PAC-2", MEDICO_EJEMPLO, "ECO-ABD",
                "Dolor abdominal", "Descartar litiasis biliar", Prioridad.PREFERENTE, ayer.minusDays(5).atTime(9, 0),
                EstadoSolicitud.CITADA));
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-21B", "PAC-1", OTRO_MEDICO_EJEMPLO, "RM-RODILLA",
                "Dolor de rodilla tras caída", "Descartar rotura de menisco", Prioridad.ORDINARIA,
                ayer.minusDays(10).atTime(10, 0), EstadoSolicitud.CITADA));
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-21C", "PAC-3", MEDICO_EJEMPLO, "RX-TORAX",
                "Tos persistente", "Control evolutivo", Prioridad.ORDINARIA, ayer.minusDays(3).atTime(12, 0),
                EstadoSolicitud.CITADA));
        citas.guardar(new Cita(CITA_PASADA, "PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO-1",
                ayer.atTime(11, 0), EstadoCita.PROGRAMADA, "SOL-EJ-21A"));
        citas.guardar(new Cita(CITA_FUTURA, "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RM-1",
                manana.atTime(10, 0), EstadoCita.PROGRAMADA, "SOL-EJ-21B"));
        citas.guardar(new Cita(CITA_CANCELADA, "PAC-3", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-2",
                ayer.atTime(13, 0), EstadoCita.CANCELADA, "SOL-EJ-21C"));
        incidencias.anadir(CITA_PASADA, MEDICO_EJEMPLO, ayer.atTime(11, 30), TipoIncidencia.TECNICA,
                GravedadIncidencia.ORDINARIA, "La prueba empezó 20 minutos tarde por la calibración del ecógrafo.");
        return new RegistroIncidenciasServiceImpl(
                new ControlAccesoMedicoEnMemoria(Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)),
                citas, solicitudes, catalogo, incidencias, reloj);
    }
}

package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Set;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU14 con las implementaciones en memoria y datos de ejemplo ficticios (D-08).
 * Es el punto de entrada que usan los clientes mientras la comunicación sea simulada (D-13).
 *
 * <p>Los datos de ejemplo cubren cada caso de la pantalla: del {@link #MEDICO_EJEMPLO}, una solicitud
 * pendiente (se puede gestionar), una citada y una realizada (no se pueden); del
 * {@link #OTRO_MEDICO_EJEMPLO}, una pendiente que el primero no puede ver ni tocar.
 */
public final class FabricaGestionSolicitudes {

    public static final String MEDICO_EJEMPLO = FabricaSolicitudPruebas.MEDICO_EJEMPLO;
    public static final String OTRO_MEDICO_EJEMPLO = FabricaSolicitudPruebas.OTRO_MEDICO_EJEMPLO;

    public static final String SOLICITUD_PENDIENTE_EJEMPLO = "SOL-EJ-1";
    public static final String SOLICITUD_CITADA_EJEMPLO = "SOL-EJ-2";
    public static final String SOLICITUD_REALIZADA_EJEMPLO = "SOL-EJ-3";
    public static final String SOLICITUD_DE_OTRO_MEDICO_EJEMPLO = "SOL-EJ-4";

    private FabricaGestionSolicitudes() {
    }

    public static IGestionSolicitudesService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new SolicitudRepositoryEnMemoria(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe el repositorio y el reloj, para compartir las solicitudes con el CU11 (una
     * solicitud recién creada aparece en la gestión) y para poder probarla con una fecha fija.
     */
    public static IGestionSolicitudesService crearConDatosDeEjemplo(ISolicitudRepository repositorio, Clock reloj) {
        return crearConDatosDeEjemplo(repositorio, reloj, CatalogoPruebasEnMemoria.conDatosDeEjemplo());
    }

    /** Variante que además recibe el catálogo que configura el administrador (CU32, D-25). */
    public static IGestionSolicitudesService crearConDatosDeEjemplo(ISolicitudRepository repositorio, Clock reloj,
                                                                    ICatalogoPruebas catalogo) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        repositorio.guardar(new SolicitudPruebaDiagnostica(SOLICITUD_PENDIENTE_EJEMPLO, "PAC-1", MEDICO_EJEMPLO,
                "RX-TORAX", "Tos persistente de tres semanas", "Descartar neumonía", Prioridad.PREFERENTE,
                ahora.minusHours(2), EstadoSolicitud.PENDIENTE));
        repositorio.guardar(new SolicitudPruebaDiagnostica(SOLICITUD_CITADA_EJEMPLO, "PAC-3", MEDICO_EJEMPLO,
                "ECO-ABD", "Dolor abdominal recurrente", "Valorar litiasis biliar", Prioridad.ORDINARIA,
                ahora.minusDays(3), EstadoSolicitud.CITADA));
        repositorio.guardar(new SolicitudPruebaDiagnostica(SOLICITUD_REALIZADA_EJEMPLO, "PAC-1", MEDICO_EJEMPLO,
                "MAMO", "Cribado", "Programa de detección precoz", Prioridad.ORDINARIA,
                ahora.minusDays(20), EstadoSolicitud.REALIZADA));
        repositorio.guardar(new SolicitudPruebaDiagnostica(SOLICITUD_DE_OTRO_MEDICO_EJEMPLO, "PAC-2",
                OTRO_MEDICO_EJEMPLO, "RM-RODILLA", "Gonalgia tras traumatismo", "Descartar rotura de menisco",
                Prioridad.URGENTE, ahora.minusDays(1), EstadoSolicitud.PENDIENTE));
        return new GestionSolicitudesServiceImpl(
                new ControlAccesoMedicoEnMemoria(Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)),
                catalogo,
                repositorio);
    }
}

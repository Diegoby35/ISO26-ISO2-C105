package es.uclm.esi.iso2.servidor.administracion.listaespera;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Set;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.listaespera.EntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.EstadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU28 con implementaciones en memoria y datos de ejemplo ficticios (D-08, D-13).
 */
public final class FabricaGestionListaEspera {

    public static final String ADMINISTRATIVO_EJEMPLO = FabricaGestionPacientes.ADMINISTRATIVO_EJEMPLO;
    public static final String ENTRADA_EJEMPLO_1 = "LE-EJ-1";
    public static final String ENTRADA_EJEMPLO_2 = "LE-EJ-2";
    public static final String SOLICITUD_ELEGIBLE_LIBRE = "SOL-EJ-ESP";

    private FabricaGestionListaEspera() {
    }

    public static IGestionListaEsperaService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(
                new ListaEsperaRepositoryEnMemoria(),
                new SolicitudRepositoryEnMemoria(),
                FabricaGestionPacientes.repositorioDeEjemplo(),
                Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe los repositorios compartidos y el reloj (D-17), para compartir pacientes y
     * solicitudes con los demás casos de uso y probar con reloj fijo.
     */
    public static IGestionListaEsperaService crearConDatosDeEjemplo(IListaEsperaRepository listaEspera,
                                                                    ISolicitudRepository solicitudes,
                                                                    IPacienteRepository pacientes,
                                                                    Clock reloj) {
        poblarDatosDeEjemplo(listaEspera, solicitudes, reloj);
        IControlAccesoAdministrativo acceso = new ControlAccesoAdministrativoEnMemoria(Set.of(ADMINISTRATIVO_EJEMPLO));
        return new GestionListaEsperaServiceImpl(acceso, listaEspera, solicitudes, pacientes, reloj);
    }

    public static void poblarDatosDeEjemplo(IListaEsperaRepository listaEspera,
                                             ISolicitudRepository solicitudes,
                                             Clock reloj) {
        LocalDateTime ahora = LocalDateTime.now(reloj);

        if (solicitudes.buscarPorId("SOL-EJ-1").isEmpty()) {
            solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-1", "PAC-1", "MED-1",
                    "RX-TORAX", "Tos persistente de tres semanas", "Descartar neumonía", Prioridad.PREFERENTE,
                    ahora.minusHours(2), EstadoSolicitud.PENDIENTE));
        }
        if (solicitudes.buscarPorId("SOL-EJ-2").isEmpty()) {
            solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-2", "PAC-3", "MED-1",
                    "ECO-ABD", "Dolor abdominal recurrente", "Valorar litiasis biliar", Prioridad.ORDINARIA,
                    ahora.minusDays(3), EstadoSolicitud.CITADA));
        }
        if (solicitudes.buscarPorId("SOL-EJ-3").isEmpty()) {
            solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-3", "PAC-1", "MED-1",
                    "MAMO", "Cribado", "Programa de detección precoz", Prioridad.ORDINARIA,
                    ahora.minusDays(20), EstadoSolicitud.REALIZADA));
        }
        if (solicitudes.buscarPorId("SOL-EJ-4").isEmpty()) {
            solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-4", "PAC-2", "MED-2",
                    "RM-RODILLA", "Gonalgia tras traumatismo", "Descartar rotura de menisco", Prioridad.URGENTE,
                    ahora.minusDays(1), EstadoSolicitud.PENDIENTE));
        }
        if (solicitudes.buscarPorId(SOLICITUD_ELEGIBLE_LIBRE).isEmpty()) {
            solicitudes.guardar(new SolicitudPruebaDiagnostica(SOLICITUD_ELEGIBLE_LIBRE, "PAC-3", "MED-1",
                    "TAC-CRANEO", "Cefalea intensa persistente", "Descartar lesión intracraneal", Prioridad.PREFERENTE,
                    ahora.minusHours(1), EstadoSolicitud.PENDIENTE));
        }

        if (listaEspera.buscarPorId(ENTRADA_EJEMPLO_1).isEmpty()) {
            listaEspera.guardar(new EntradaListaEspera(
                    ENTRADA_EJEMPLO_1, "PAC-1", "SOL-EJ-1", "RX-TORAX",
                    Prioridad.PREFERENTE, "Preferente matinal", ahora.minusHours(2), EstadoEntradaListaEspera.ACTIVA));
        }
        if (listaEspera.buscarPorId(ENTRADA_EJEMPLO_2).isEmpty()) {
            listaEspera.guardar(new EntradaListaEspera(
                    ENTRADA_EJEMPLO_2, "PAC-2", "SOL-EJ-4", "RM-RODILLA",
                    Prioridad.URGENTE, "Prioridad traumatología", ahora.minusDays(1), EstadoEntradaListaEspera.ACTIVA));
        }
    }
}

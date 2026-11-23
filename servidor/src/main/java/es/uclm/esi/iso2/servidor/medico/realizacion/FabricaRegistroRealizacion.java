package es.uclm.esi.iso2.servidor.medico.realizacion;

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
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU20 con las implementaciones en memoria y datos de ejemplo ficticios (D-08):
 * dos pruebas citadas ayer y pendientes de registrar, una sin requisitos y otra que exige preparación y
 * consentimiento. Es el punto de entrada de los clientes mientras la comunicación sea simulada (D-13).
 */
public final class FabricaRegistroRealizacion {

    public static final String MEDICO_EJEMPLO = "MED-1";
    public static final String OTRO_MEDICO_EJEMPLO = "MED-2";
    /** Radiografía de tórax: sin preparación ni consentimiento. */
    public static final String CITA_SIN_REQUISITOS = "CITA-EJ-4";
    /** TAC abdominal con contraste: exige preparación (ayuno) y consentimiento. */
    public static final String CITA_CON_REQUISITOS = "CITA-EJ-5";

    private FabricaRegistroRealizacion() {
    }

    public static IRegistroRealizacionService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                new RealizacionRepositoryEnMemoria(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe los repositorios y el reloj, para compartir las citas con el CU16 y el CU25 (y las
     * realizaciones con el CU18) y para probarla con una fecha fija.
     */
    public static IRegistroRealizacionService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                     ISolicitudRepository solicitudes,
                                                                     IRealizacionRepository realizaciones,
                                                                     Clock reloj) {
        return crearConDatosDeEjemplo(citas, solicitudes, realizaciones, reloj,
                CatalogoPruebasEnMemoria.conDatosDeEjemplo());
    }

    /** Variante que además recibe el catálogo que configura el administrador (CU32, D-25). */
    public static IRegistroRealizacionService crearConDatosDeEjemplo(ICitaRepository citas,
                                                                     ISolicitudRepository solicitudes,
                                                                     IRealizacionRepository realizaciones,
                                                                     Clock reloj, ICatalogoPruebas catalogo) {
        LocalDate ayer = LocalDate.now(reloj).minusDays(1);
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-5", "PAC-1", MEDICO_EJEMPLO, "RX-TORAX",
                "Tos persistente", "Descartar neumonía", Prioridad.ORDINARIA, ayer.minusDays(7).atTime(9, 0),
                EstadoSolicitud.CITADA));
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-EJ-6", "PAC-3", OTRO_MEDICO_EJEMPLO, "TAC-ABD",
                "Dolor abdominal", "Sospecha de apendicitis", Prioridad.PREFERENTE, ayer.minusDays(3).atTime(12, 0),
                EstadoSolicitud.CITADA));
        citas.guardar(new Cita(CITA_SIN_REQUISITOS, "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                ayer.atTime(9, 0), EstadoCita.PROGRAMADA, "SOL-EJ-5"));
        citas.guardar(new Cita(CITA_CON_REQUISITOS, "PAC-3", TipoCita.PRUEBA_DIAGNOSTICA, null, "TAC-1",
                ayer.atTime(10, 0), EstadoCita.PROGRAMADA, "SOL-EJ-6"));
        return new RegistroRealizacionServiceImpl(
                new ControlAccesoMedicoEnMemoria(Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)),
                citas, solicitudes, catalogo, realizaciones, reloj);
    }
}
